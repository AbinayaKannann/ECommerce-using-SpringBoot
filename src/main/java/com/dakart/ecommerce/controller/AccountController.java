package com.dakart.ecommerce.controller;

import com.dakart.ecommerce.config.GlobalModelAttributes;
import com.dakart.ecommerce.dto.ProfileUpdateDto;
import com.dakart.ecommerce.dto.RegistrationDto;
import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.Order;
import com.dakart.ecommerce.entity.OrderProduct;
import com.dakart.ecommerce.entity.UserProfile;
import com.dakart.ecommerce.repository.OrderRepository;
import com.dakart.ecommerce.service.AccountService;
import com.dakart.ecommerce.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Controller
@RequestMapping("/accounts")
public class AccountController {

    private final AccountService accountService;
    private final OrderService orderService;
    private final OrderRepository orderRepository;
    private final GlobalModelAttributes globalModelAttributes;

    public AccountController(AccountService accountService,
                             OrderService orderService,
                             OrderRepository orderRepository,
                             GlobalModelAttributes globalModelAttributes) {
        this.accountService = accountService;
        this.orderService = orderService;
        this.orderRepository = orderRepository;
        this.globalModelAttributes = globalModelAttributes;
    }

    private String resolveBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean standardPort = ("http".equals(scheme) && port == 80) || ("https".equals(scheme) && port == 443);
        return scheme + "://" + host + (standardPort ? "" : ":" + port);
    }

    @GetMapping({"/register", "/register/"})
    public String registerForm(Model model) {
        if (!model.containsAttribute("registrationDto")) {
            model.addAttribute("registrationDto", new RegistrationDto());
        }
        return "accounts/register";
    }

    @PostMapping({"/register", "/register/"})
    public String registerSubmit(@Valid @ModelAttribute RegistrationDto registrationDto,
                                 BindingResult bindingResult,
                                 HttpServletRequest request,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            return "accounts/register";
        }
        try {
            String activationLink = accountService.registerUser(registrationDto, resolveBaseUrl(request));
            request.getSession(true).setAttribute("DEV_ACTIVATION_LINK", activationLink);
            return "redirect:/accounts/login?command=verification&email=" + registrationDto.getEmail();
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "accounts/register";
        }
    }

    @GetMapping({"/login", "/login/"})
    public String loginPage(@RequestParam(required = false) String command,
                            @RequestParam(required = false) String email,
                            @RequestParam(required = false) String error,
                            @RequestParam(required = false) String next,
                            HttpServletRequest request,
                            Model model) {
        model.addAttribute("command", command);
        model.addAttribute("email", email);
        model.addAttribute("next", next);
        if (error != null && !error.isBlank()) {
            model.addAttribute("errorMessage", error);
        }
        HttpSession session = request.getSession(false);
        if (session != null && "verification".equals(command)) {
            Object devLink = session.getAttribute("DEV_ACTIVATION_LINK");
            if (devLink != null) {
                model.addAttribute("devActivationLink", devLink.toString());
            }
        }
        return "accounts/login";
    }

    @GetMapping({"/activate/{uidb64}/{token}", "/activate/{uidb64}/{token}/"})
    public String activate(@PathVariable String uidb64,
                           @PathVariable String token,
                           RedirectAttributes redirectAttributes) {
        boolean activated = accountService.activateAccount(uidb64, token);
        if (activated) {
            redirectAttributes.addFlashAttribute("successMessage", "Congratulations! Your account is activated.");
            return "redirect:/accounts/login";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid activation link");
            return "redirect:/accounts/register";
        }
    }

    @GetMapping({"/forgotPassword", "/forgotPassword/"})
    public String forgotPasswordForm() {
        return "accounts/forgotPassword";
    }

    @PostMapping({"/forgotPassword", "/forgotPassword/"})
    public String forgotPasswordSubmit(@RequestParam String email,
                                       HttpServletRequest request,
                                       RedirectAttributes redirectAttributes) {
        try {
            String resetLink = accountService.initiatePasswordReset(email, resolveBaseUrl(request));
            redirectAttributes.addFlashAttribute("successMessage", "Password reset email has been sent to your email address.");
            redirectAttributes.addFlashAttribute("devResetLink", resetLink);
            return "redirect:/accounts/login";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/accounts/forgotPassword";
        }
    }

    @GetMapping({"/resetpassword_validate/{uidb64}/{token}", "/resetpassword_validate/{uidb64}/{token}/"})
    public String resetPasswordValidate(@PathVariable String uidb64,
                                        @PathVariable String token,
                                        HttpServletRequest request,
                                        RedirectAttributes redirectAttributes) {
        Optional<Long> uidOpt = accountService.validateResetToken(uidb64, token);
        if (uidOpt.isPresent()) {
            request.getSession(true).setAttribute("RESET_UID", uidOpt.get());
            redirectAttributes.addFlashAttribute("successMessage", "Please reset your password");
            return "redirect:/accounts/resetPassword";
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "This link has been expired!");
            return "redirect:/accounts/login";
        }
    }

    @GetMapping({"/resetPassword", "/resetPassword/"})
    public String resetPasswordForm(HttpServletRequest request, RedirectAttributes redirectAttributes) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("RESET_UID") == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Session expired. Please request a new reset link.");
            return "redirect:/accounts/forgotPassword";
        }
        return "accounts/resetPassword";
    }

    @PostMapping({"/resetPassword", "/resetPassword/"})
    public String resetPasswordSubmit(@RequestParam String password,
                                      @RequestParam("confirm_password") String confirmPassword,
                                      HttpServletRequest request,
                                      RedirectAttributes redirectAttributes) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("RESET_UID") == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Session expired. Please request a new reset link.");
            return "redirect:/accounts/forgotPassword";
        }
        Long uid = (Long) session.getAttribute("RESET_UID");
        try {
            accountService.resetPassword(uid, password, confirmPassword);
            session.removeAttribute("RESET_UID");
            redirectAttributes.addFlashAttribute("successMessage", "Password reset successful");
            return "redirect:/accounts/login";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/accounts/resetPassword";
        }
    }

    @GetMapping({"", "/", "/dashboard", "/dashboard/"})
    public String dashboard(Model model) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return "redirect:/accounts/login";
        }
        long ordersCount = orderService.countUserOrders(user);
        UserProfile userProfile = accountService.getOrCreateProfile(user);
        List<Order> recentOrders = orderService.getUserOrders(user);
        double totalSpent = recentOrders.stream()
                .mapToDouble(o -> o.getOrderTotal() != null ? o.getOrderTotal() : 0.0)
                .sum();

        model.addAttribute("ordersCount", ordersCount);
        model.addAttribute("totalSpent", Math.round(totalSpent * 100.0) / 100.0);
        model.addAttribute("userProfile", userProfile);
        model.addAttribute("recentOrders", recentOrders.stream().limit(5).toList());
        return "accounts/dashboard";
    }

    @GetMapping({"/my_orders", "/my_orders/"})
    public String myOrders(Model model) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return "redirect:/accounts/login";
        }
        List<Order> orders = orderService.getUserOrders(user);
        model.addAttribute("orders", orders);
        return "accounts/my_orders";
    }

    @GetMapping({"/edit_profile", "/edit_profile/"})
    public String editProfileForm(Model model) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return "redirect:/accounts/login";
        }
        UserProfile userProfile = accountService.getOrCreateProfile(user);
        ProfileUpdateDto dto = new ProfileUpdateDto();
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setPhoneNumber(user.getPhoneNumber());
        dto.setAddressLine1(userProfile.getAddressLine1());
        dto.setAddressLine2(userProfile.getAddressLine2());
        dto.setCity(userProfile.getCity());
        dto.setState(userProfile.getState());
        dto.setCountry(userProfile.getCountry());

        model.addAttribute("profileDto", dto);
        model.addAttribute("userProfile", userProfile);
        return "accounts/edit_profile";
    }

    @PostMapping({"/edit_profile", "/edit_profile/"})
    public String editProfileSubmit(@ModelAttribute ProfileUpdateDto profileDto,
                                    @RequestParam(value = "profilePictureFile", required = false) MultipartFile profilePictureFile,
                                    RedirectAttributes redirectAttributes) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return "redirect:/accounts/login";
        }
        try {
            accountService.updateProfile(user, profileDto, profilePictureFile);
            redirectAttributes.addFlashAttribute("successMessage", "Your profile has been updated.");
        } catch (IOException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Could not save profile picture: " + e.getMessage());
        }
        return "redirect:/accounts/edit_profile";
    }

    @GetMapping({"/change_password", "/change_password/"})
    public String changePasswordForm() {
        return "accounts/change_password";
    }

    @PostMapping({"/change_password", "/change_password/"})
    public String changePasswordSubmit(@RequestParam("current_password") String currentPassword,
                                       @RequestParam("new_password") String newPassword,
                                       @RequestParam("confirm_password") String confirmPassword,
                                       RedirectAttributes redirectAttributes) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return "redirect:/accounts/login";
        }
        try {
            accountService.changePassword(user, currentPassword, newPassword, confirmPassword);
            redirectAttributes.addFlashAttribute("successMessage", "Password updated successfully.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/accounts/change_password";
    }

    @GetMapping({"/order_detail/{orderId}", "/order_detail/{orderId}/"})
    public String orderDetail(@PathVariable String orderId, Model model, RedirectAttributes redirectAttributes) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return "redirect:/accounts/login";
        }
        Optional<Order> orderOpt = orderRepository.findByOrderNumber(orderId);
        if (orderOpt.isEmpty() || (!orderOpt.get().getUser().getId().equals(user.getId()) && !user.isAdmin())) {
            redirectAttributes.addFlashAttribute("errorMessage", "Order not found.");
            return "redirect:/accounts/my_orders";
        }
        Order order = orderOpt.get();
        List<OrderProduct> orderDetail = orderService.getOrderProducts(order.getId());
        double subtotal = orderDetail.stream()
                .mapToDouble(i -> i.getProductPrice() * i.getQuantity())
                .sum();
        model.addAttribute("orderDetail", orderDetail);
        model.addAttribute("order", order);
        model.addAttribute("subtotal", subtotal);
        return "accounts/order_detail";
    }
}
