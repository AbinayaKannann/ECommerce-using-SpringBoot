package com.dakart.ecommerce.service;

import com.dakart.ecommerce.dto.ProfileUpdateDto;
import com.dakart.ecommerce.dto.RegistrationDto;
import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.UserProfile;
import com.dakart.ecommerce.repository.AccountRepository;
import com.dakart.ecommerce.repository.UserProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${app.media.location:media}")
    private String mediaLocation;

    public AccountService(AccountRepository accountRepository,
                          UserProfileRepository userProfileRepository,
                          PasswordEncoder passwordEncoder,
                          EmailService emailService) {
        this.accountRepository = accountRepository;
        this.userProfileRepository = userProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    @Transactional
    public String registerUser(RegistrationDto dto, String baseUrl) {
        if (accountRepository.existsByEmailIgnoreCase(dto.getEmail().trim())) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new IllegalArgumentException("Password does not match!");
        }

        String email = dto.getEmail().trim().toLowerCase();
        String baseUsername = email.split("@")[0].replaceAll("[^a-zA-Z0-9_]", "");
        if (baseUsername.isBlank()) baseUsername = "user";
        String username = baseUsername;
        int suffix = 1;
        while (accountRepository.existsByUsernameIgnoreCase(username)) {
            username = baseUsername + suffix++;
        }

        String token = UUID.randomUUID().toString().replace("-", "");

        Account account = new Account();
        account.setFirstName(dto.getFirstName().trim());
        account.setLastName(dto.getLastName().trim());
        account.setEmail(email);
        account.setUsername(username);
        account.setPhoneNumber(dto.getPhoneNumber() != null ? dto.getPhoneNumber().trim() : "");
        account.setPassword(passwordEncoder.encode(dto.getPassword()));
        account.setActive(false);
        account.setVerificationToken(token);
        account.setDateJoined(LocalDateTime.now());
        account.setLastLogin(LocalDateTime.now());
        account = accountRepository.save(account);

        UserProfile profile = new UserProfile();
        profile.setUser(account);
        profile.setProfilePicture("default/default-user.png");
        userProfileRepository.save(profile);

        String uidb64 = Base64.getUrlEncoder().withoutPadding().encodeToString(account.getId().toString().getBytes());
        String activationLink = baseUrl + "/accounts/activate/" + uidb64 + "/" + token;

        String emailBody = String.format(
                "Hi %s,\n\nPlease click on below link to confirm your registration:\n%s\n\nIf you think it's not you, please ignore this email.",
                account.getFirstName(), activationLink
        );
        emailService.sendEmail(account.getEmail(), "Please activate your account", emailBody);
        return activationLink;
    }

    @Transactional
    public boolean activateAccount(String uidb64, String token) {
        try {
            String decodedId = new String(Base64.getUrlDecoder().decode(uidb64));
            Long userId = Long.parseLong(decodedId);
            Optional<Account> opt = accountRepository.findById(userId);
            if (opt.isPresent()) {
                Account account = opt.get();
                if (token != null && token.equals(account.getVerificationToken())) {
                    account.setActive(true);
                    account.setVerificationToken(null);
                    accountRepository.save(account);
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    @Transactional
    public String initiatePasswordReset(String email, String baseUrl) {
        Account account = accountRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new IllegalArgumentException("Account does not exist!"));

        String token = UUID.randomUUID().toString().replace("-", "");
        account.setResetPasswordToken(token);
        account.setResetTokenExpiry(LocalDateTime.now().plusHours(2));
        accountRepository.save(account);

        String uidb64 = Base64.getUrlEncoder().withoutPadding().encodeToString(account.getId().toString().getBytes());
        String resetLink = baseUrl + "/accounts/resetpassword_validate/" + uidb64 + "/" + token;

        String body = String.format(
                "Hi %s,\n\nAs requested, please click below link to reset your password:\n%s\n\nIf you think it's not you, please ignore this email.",
                account.getFirstName(), resetLink
        );
        emailService.sendEmail(account.getEmail(), "Reset Your Password", body);
        return resetLink;
    }

    public Optional<Long> validateResetToken(String uidb64, String token) {
        try {
            String decodedId = new String(Base64.getUrlDecoder().decode(uidb64));
            Long userId = Long.parseLong(decodedId);
            Optional<Account> opt = accountRepository.findById(userId);
            if (opt.isPresent()) {
                Account account = opt.get();
                if (token != null && token.equals(account.getResetPasswordToken())
                        && account.getResetTokenExpiry() != null
                        && account.getResetTokenExpiry().isAfter(LocalDateTime.now())) {
                    return Optional.of(userId);
                }
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }

    @Transactional
    public void resetPassword(Long userId, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Password do not match!");
        }
        Account account = accountRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        account.setPassword(passwordEncoder.encode(newPassword));
        account.setResetPasswordToken(null);
        account.setResetTokenExpiry(null);
        accountRepository.save(account);
    }

    public UserProfile getOrCreateProfile(Account account) {
        return userProfileRepository.findByUser(account).orElseGet(() -> {
            UserProfile p = new UserProfile();
            p.setUser(account);
            p.setProfilePicture("default/default-user.png");
            return userProfileRepository.save(p);
        });
    }

    @Transactional
    public void updateProfile(Account account, ProfileUpdateDto dto, MultipartFile profilePictureFile) throws IOException {
        account.setFirstName(dto.getFirstName().trim());
        account.setLastName(dto.getLastName().trim());
        account.setPhoneNumber(dto.getPhoneNumber() != null ? dto.getPhoneNumber().trim() : "");
        accountRepository.save(account);

        UserProfile profile = getOrCreateProfile(account);
        profile.setAddressLine1(dto.getAddressLine1() != null ? dto.getAddressLine1().trim() : "");
        profile.setAddressLine2(dto.getAddressLine2() != null ? dto.getAddressLine2().trim() : "");
        profile.setCity(dto.getCity() != null ? dto.getCity().trim() : "");
        profile.setState(dto.getState() != null ? dto.getState().trim() : "");
        profile.setCountry(dto.getCountry() != null ? dto.getCountry().trim() : "");

        if (profilePictureFile != null && !profilePictureFile.isEmpty()) {
            String originalName = profilePictureFile.getOriginalFilename();
            String ext = "";
            if (originalName != null && originalName.contains(".")) {
                ext = originalName.substring(originalName.lastIndexOf("."));
            }
            String fileName = "user_" + account.getId() + "_" + UUID.randomUUID().toString().substring(0, 8) + ext;
            Path uploadDir = Paths.get(mediaLocation, "userprofile");
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(fileName);
            Files.copy(profilePictureFile.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            profile.setProfilePicture("userprofile/" + fileName);
        }
        userProfileRepository.save(profile);
    }

    @Transactional
    public void changePassword(Account account, String currentPassword, String newPassword, String confirmPassword) {
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Password does not match!");
        }
        if (!passwordEncoder.matches(currentPassword, account.getPassword())) {
            throw new IllegalArgumentException("Please enter valid current password");
        }
        account.setPassword(passwordEncoder.encode(newPassword));
        accountRepository.save(account);
    }
}
