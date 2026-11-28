package com.dakart.ecommerce.config;

import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.repository.AccountRepository;
import com.dakart.ecommerce.service.AccountPrincipal;
import com.dakart.ecommerce.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   CartService cartService,
                                                   AccountRepository accountRepository) throws Exception {
        HttpSessionRequestCache requestCache = new HttpSessionRequestCache();

        AuthenticationSuccessHandler successHandler = (HttpServletRequest request, HttpServletResponse response,
                                                        org.springframework.security.core.Authentication authentication) -> {
            if (authentication.getPrincipal() instanceof AccountPrincipal principal) {
                Account account = accountRepository.findById(principal.getAccount().getId())
                        .orElse(principal.getAccount());
                account.setLastLogin(LocalDateTime.now());
                accountRepository.save(account);
                cartService.mergeGuestCartToUser(request, account);
            }

            request.getSession(true).setAttribute("FLASH_SUCCESS", "You are now logged in.");

            String nextParam = request.getParameter("next");
            if (nextParam != null && nextParam.startsWith("/") && !nextParam.startsWith("//")) {
                response.sendRedirect(nextParam);
                return;
            }
            SavedRequest savedRequest = requestCache.getRequest(request, response);
            if (savedRequest != null) {
                String targetUrl = savedRequest.getRedirectUrl();
                if (targetUrl != null && !targetUrl.contains("/accounts/login")) {
                    response.sendRedirect(targetUrl);
                    return;
                }
            }
            response.sendRedirect("/accounts/dashboard");
        };

        AuthenticationFailureHandler failureHandler = (request, response, exception) -> {
            String msg = "Invalid login credentials";
            if (exception instanceof DisabledException) {
                msg = "Your account is not activated yet. Please verify your email first.";
            }
            String encoded = URLEncoder.encode(msg, StandardCharsets.UTF_8);
            response.sendRedirect("/accounts/login?error=" + encoded);
        };

        http
            .requestCache(cache -> cache.requestCache(requestCache))
            .csrf(csrf -> csrf
                .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/home",
                    "/store", "/store/", "/store/category/**", "/store/search", "/store/search/**",
                    "/cart", "/cart/", "/cart/add_cart/**", "/cart/remove_cart/**", "/cart/remove_cart_item/**",
                    "/accounts/register", "/accounts/register/**",
                    "/accounts/login", "/accounts/login/**",
                    "/accounts/activate/**",
                    "/accounts/forgotPassword", "/accounts/forgotPassword/**",
                    "/accounts/resetpassword_validate/**",
                    "/accounts/resetPassword", "/accounts/resetPassword/**",
                    "/admin", "/admin/**",
                    "/api/**",
                    "/css/**", "/js/**", "/images/**", "/fonts/**", "/media/**", "/favicon.ico"
                ).permitAll()
                .requestMatchers("/securelogin/**").hasRole("ADMIN")
                .requestMatchers(
                    "/cart/checkout", "/cart/checkout/**",
                    "/orders/**",
                    "/store/submit_review/**",
                    "/accounts", "/accounts/", "/accounts/dashboard",
                    "/accounts/my_orders", "/accounts/edit_profile",
                    "/accounts/change_password", "/accounts/order_detail/**",
                    "/accounts/logout"
                ).authenticated()
                .anyRequest().permitAll()
            )
            .formLogin(form -> form
                .loginPage("/accounts/login")
                .loginProcessingUrl("/accounts/login")
                .usernameParameter("email")
                .passwordParameter("password")
                .successHandler(successHandler)
                .failureHandler(failureHandler)
                .permitAll()
            )
            .logout(logout -> logout
                .logoutRequestMatcher(new AntPathRequestMatcher("/accounts/logout"))
                .logoutSuccessHandler((request, response, authentication) -> {
                    request.getSession(true).setAttribute("FLASH_SUCCESS", "You are logged out.");
                    response.sendRedirect("/accounts/login");
                })
                .invalidateHttpSession(false)
                .permitAll()
            );

        return http.build();
    }
}
