package com.dakart.ecommerce.controller;

import com.dakart.ecommerce.config.GlobalModelAttributes;
import com.dakart.ecommerce.dto.ReviewDto;
import com.dakart.ecommerce.entity.*;
import com.dakart.ecommerce.service.CartService;
import com.dakart.ecommerce.service.StoreService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/store")
public class StoreController {

    private final StoreService storeService;
    private final CartService cartService;
    private final GlobalModelAttributes globalModelAttributes;

    public StoreController(StoreService storeService,
                           CartService cartService,
                           GlobalModelAttributes globalModelAttributes) {
        this.storeService = storeService;
        this.cartService = cartService;
        this.globalModelAttributes = globalModelAttributes;
    }

    @GetMapping({"", "/"})
    public String storeAll(@RequestParam(defaultValue = "1") int page,
                           @RequestParam(required = false) Integer minPrice,
                           @RequestParam(required = false) Integer maxPrice,
                           @RequestParam(defaultValue = "default") String sort,
                           Model model) {
        Page<Product> productPage = storeService.getStoreProducts(null, minPrice, maxPrice, sort, page, 6);
        model.addAttribute("products", productPage);
        model.addAttribute("productCount", productPage.getTotalElements());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("sort", sort);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("isSearch", false);
        return "store/store";
    }

    @GetMapping({"/category/{categorySlug}", "/category/{categorySlug}/"})
    public String storeByCategory(@PathVariable String categorySlug,
                                  @RequestParam(defaultValue = "1") int page,
                                  @RequestParam(required = false) Integer minPrice,
                                  @RequestParam(required = false) Integer maxPrice,
                                  @RequestParam(defaultValue = "default") String sort,
                                  Model model) {
        Page<Product> productPage = storeService.getStoreProducts(categorySlug, minPrice, maxPrice, sort, page, 6);
        Category category = storeService.getCategoryBySlug(categorySlug).orElse(null);
        model.addAttribute("products", productPage);
        model.addAttribute("productCount", productPage.getTotalElements());
        model.addAttribute("activeCategory", category);
        model.addAttribute("categorySlug", categorySlug);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("sort", sort);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("isSearch", false);
        return "store/store";
    }

    @GetMapping({"/category/{categorySlug}/{productSlug}", "/category/{categorySlug}/{productSlug}/"})
    public String productDetail(@PathVariable String categorySlug,
                                @PathVariable String productSlug,
                                HttpServletRequest request,
                                Model model) {
        Product singleProduct = storeService.getProductDetail(categorySlug, productSlug);
        Account user = globalModelAttributes.resolveCurrentUser();
        boolean inCart = cartService.isProductInCart(singleProduct, user, request);
        boolean orderProduct = storeService.hasUserOrderedProduct(user, singleProduct.getId());
        List<ReviewRating> reviews = storeService.getProductReviews(singleProduct.getId());
        List<ProductGallery> productGallery = storeService.getProductGallery(singleProduct.getId());

        model.addAttribute("singleProduct", singleProduct);
        model.addAttribute("inCart", inCart);
        model.addAttribute("orderProduct", orderProduct);
        model.addAttribute("reviews", reviews);
        model.addAttribute("productGallery", productGallery);
        return "store/product_detail";
    }

    @GetMapping({"/search", "/search/"})
    public String search(@RequestParam(value = "keyword", required = false, defaultValue = "") String keyword,
                         @RequestParam(defaultValue = "1") int page,
                         Model model) {
        Page<Product> productPage = storeService.searchProducts(keyword, page, 9);
        model.addAttribute("products", productPage);
        model.addAttribute("productCount", productPage.getTotalElements());
        model.addAttribute("keyword", keyword);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("isSearch", true);
        return "store/store";
    }

    @PostMapping({"/submit_review/{productId}", "/submit_review/{productId}/"})
    public String submitReview(@PathVariable Long productId,
                               @ModelAttribute ReviewDto reviewDto,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return "redirect:/accounts/login";
        }
        boolean updated = storeService.submitOrUpdateReview(productId, user, reviewDto, request.getRemoteAddr());
        redirectAttributes.addFlashAttribute("successMessage",
                updated ? "Thank you! Your review has been updated." : "Thank you! Your review has been submitted.");

        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank()) {
            return "redirect:" + referer;
        }
        return "redirect:/store";
    }
}
