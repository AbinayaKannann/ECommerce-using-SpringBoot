package com.dakart.ecommerce.controller;

import com.dakart.ecommerce.config.GlobalModelAttributes;
import com.dakart.ecommerce.dto.CartSummaryDto;
import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.UserProfile;
import com.dakart.ecommerce.service.AccountService;
import com.dakart.ecommerce.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;
    private final AccountService accountService;
    private final GlobalModelAttributes globalModelAttributes;

    public CartController(CartService cartService,
                          AccountService accountService,
                          GlobalModelAttributes globalModelAttributes) {
        this.cartService = cartService;
        this.accountService = accountService;
        this.globalModelAttributes = globalModelAttributes;
    }

    @GetMapping({"", "/"})
    public String cart(HttpServletRequest request, Model model) {
        Account user = globalModelAttributes.resolveCurrentUser();
        CartSummaryDto summary = cartService.getCartSummary(user, request);
        model.addAttribute("cartItems", summary.getCartItems());
        model.addAttribute("total", summary.getTotal());
        model.addAttribute("quantity", summary.getQuantity());
        model.addAttribute("tax", summary.getTax());
        model.addAttribute("grandTotal", summary.getGrandTotal());
        return "store/cart";
    }

    @PostMapping({"/add_cart/{productId}", "/add_cart/{productId}/"})
    public String addCart(@PathVariable Long productId,
                          @RequestParam Map<String, String> params,
                          HttpServletRequest request) {
        Account user = globalModelAttributes.resolveCurrentUser();
        cartService.addToCart(productId, user, request, params);
        return "redirect:/cart";
    }

    @GetMapping({"/remove_cart/{productId}/{cartItemId}", "/remove_cart/{productId}/{cartItemId}/"})
    public String removeCart(@PathVariable Long productId,
                             @PathVariable Long cartItemId,
                             HttpServletRequest request) {
        Account user = globalModelAttributes.resolveCurrentUser();
        cartService.decrementCartItem(productId, cartItemId, user, request);
        return "redirect:/cart";
    }

    @GetMapping({"/remove_cart_item/{productId}/{cartItemId}", "/remove_cart_item/{productId}/{cartItemId}/"})
    public String removeCartItem(@PathVariable Long productId,
                                 @PathVariable Long cartItemId,
                                 HttpServletRequest request) {
        Account user = globalModelAttributes.resolveCurrentUser();
        cartService.removeCartItem(productId, cartItemId, user, request);
        return "redirect:/cart";
    }

    @GetMapping({"/checkout", "/checkout/"})
    public String checkout(HttpServletRequest request, Model model) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return "redirect:/accounts/login";
        }
        CartSummaryDto summary = cartService.getCartSummary(user, request);
        if (summary.getCartItems().isEmpty()) {
            return "redirect:/store";
        }
        UserProfile profile = accountService.getOrCreateProfile(user);
        model.addAttribute("cartItems", summary.getCartItems());
        model.addAttribute("total", summary.getTotal());
        model.addAttribute("quantity", summary.getQuantity());
        model.addAttribute("tax", summary.getTax());
        model.addAttribute("grandTotal", summary.getGrandTotal());
        model.addAttribute("userProfile", profile);
        return "store/checkout";
    }
}
