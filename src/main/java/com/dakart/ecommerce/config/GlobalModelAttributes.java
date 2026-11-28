package com.dakart.ecommerce.config;

import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.Category;
import com.dakart.ecommerce.repository.AccountRepository;
import com.dakart.ecommerce.repository.CategoryRepository;
import com.dakart.ecommerce.service.AccountPrincipal;
import com.dakart.ecommerce.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;

@ControllerAdvice
public class GlobalModelAttributes {

    private final CategoryRepository categoryRepository;
    private final CartService cartService;
    private final AccountRepository accountRepository;

    @Value("${app.paypal.client-id:}")
    private String paypalClientId;

    public GlobalModelAttributes(CategoryRepository categoryRepository,
                                 CartService cartService,
                                 AccountRepository accountRepository) {
        this.categoryRepository = categoryRepository;
        this.cartService = cartService;
        this.accountRepository = accountRepository;
    }

    @ModelAttribute
    public void populateGlobalAttributes(Model model, HttpServletRequest request) {
        List<Category> links = categoryRepository.findAll();
        model.addAttribute("links", links);

        Account currentUser = resolveCurrentUser();
        model.addAttribute("currentUser", currentUser);

        int cartCount = cartService.getCartCount(currentUser, request);
        model.addAttribute("cartCount", cartCount);

        model.addAttribute("currentPath", request.getRequestURI());
        model.addAttribute("paypalClientId", paypalClientId);

        HttpSession session = request.getSession(false);
        if (session != null) {
            Object flashSuccess = session.getAttribute("FLASH_SUCCESS");
            if (flashSuccess != null) {
                model.addAttribute("flashSuccess", flashSuccess.toString());
                session.removeAttribute("FLASH_SUCCESS");
            }
            Object flashError = session.getAttribute("FLASH_ERROR");
            if (flashError != null) {
                model.addAttribute("flashError", flashError.toString());
                session.removeAttribute("FLASH_ERROR");
            }
        }
    }

    public Account resolveCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof AccountPrincipal principal) {
            return accountRepository.findById(principal.getAccount().getId()).orElse(principal.getAccount());
        }
        return null;
    }
}
