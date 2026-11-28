package com.dakart.ecommerce.controller;

import com.dakart.ecommerce.entity.*;
import com.dakart.ecommerce.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Controller
public class AdminController {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final VariationRepository variationRepository;
    private final OrderRepository orderRepository;
    private final AccountRepository accountRepository;

    @Value("${app.media.location:media}")
    private String mediaLocation;

    public AdminController(ProductRepository productRepository,
                           CategoryRepository categoryRepository,
                           VariationRepository variationRepository,
                           OrderRepository orderRepository,
                           AccountRepository accountRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.variationRepository = variationRepository;
        this.orderRepository = orderRepository;
        this.accountRepository = accountRepository;
    }

    // Decoy honeypot matching Django's admin_honeypot at /admin/
    @GetMapping({"/admin", "/admin/"})
    public String adminHoneypot() {
        return "admin/honeypot";
    }

    @PostMapping({"/admin", "/admin/"})
    public String adminHoneypotPost(Model model) {
        model.addAttribute("honeypotError", "Please enter the correct username and password for a staff account.");
        return "admin/honeypot";
    }

    // Real Admin Dashboard at /securelogin (matching Django's /securelogin/)
    @GetMapping({"/securelogin", "/securelogin/"})
    public String adminDashboard(Model model) {
        List<Product> products = productRepository.findAll();
        List<Category> categories = categoryRepository.findAll();
        List<Order> orders = orderRepository.findAllByOrderByCreatedAtDesc();
        List<Account> users = accountRepository.findAll();

        double totalRevenue = orders.stream()
                .filter(Order::isOrdered)
                .mapToDouble(o -> o.getOrderTotal() != null ? o.getOrderTotal() : 0.0)
                .sum();

        model.addAttribute("products", products);
        model.addAttribute("categories", categories);
        model.addAttribute("orders", orders);
        model.addAttribute("users", users);
        model.addAttribute("orderStatuses", OrderStatus.values());
        model.addAttribute("totalRevenue", Math.round(totalRevenue * 100.0) / 100.0);
        return "admin/dashboard";
    }

    @PostMapping("/securelogin/categories/save")
    public String saveCategory(@RequestParam String categoryName,
                               @RequestParam String slug,
                               @RequestParam(required = false, defaultValue = "") String description,
                               RedirectAttributes redirectAttributes) {
        Category cat = new Category();
        cat.setCategoryName(categoryName.trim());
        cat.setSlug(slug.trim().toLowerCase().replaceAll("\\s+", "-"));
        cat.setDescription(description.trim());
        categoryRepository.save(cat);
        redirectAttributes.addFlashAttribute("successMessage", "Category created: " + cat.getCategoryName());
        return "redirect:/securelogin";
    }

    @PostMapping("/securelogin/products/save")
    public String saveProduct(@RequestParam String productName,
                              @RequestParam String slug,
                              @RequestParam Long categoryId,
                              @RequestParam Integer price,
                              @RequestParam Integer stock,
                              @RequestParam(required = false, defaultValue = "") String description,
                              @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                              RedirectAttributes redirectAttributes) throws IOException {
        Category cat = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("Category not found"));

        Product p = new Product();
        p.setProductName(productName.trim());
        p.setSlug(slug.trim().toLowerCase().replaceAll("\\s+", "-"));
        p.setCategory(cat);
        p.setPrice(price);
        p.setStock(stock);
        p.setDescription(description.trim());
        p.setAvailable(true);
        p.setCreatedDate(LocalDateTime.now());
        p.setModifiedDate(LocalDateTime.now());

        if (imageFile != null && !imageFile.isEmpty()) {
            String ext = "";
            String orig = imageFile.getOriginalFilename();
            if (orig != null && orig.contains(".")) {
                ext = orig.substring(orig.lastIndexOf("."));
            }
            String filename = "prod_" + UUID.randomUUID().toString().substring(0, 8) + ext;
            Path uploadDir = Paths.get(mediaLocation, "photos", "products");
            Files.createDirectories(uploadDir);
            Files.copy(imageFile.getInputStream(), uploadDir.resolve(filename), StandardCopyOption.REPLACE_EXISTING);
            p.setImages("photos/products/" + filename);
        } else {
            p.setImages("photos/products/default.jpg");
        }
        p = productRepository.save(p);

        for (String sz : List.of("S", "M", "L", "XL")) {
            Variation v = new Variation();
            v.setProduct(p);
            v.setVariationCategory("size");
            v.setVariationValue(sz);
            v.setActive(true);
            variationRepository.save(v);
        }
        for (String col : List.of("black", "white", "blue")) {
            Variation v = new Variation();
            v.setProduct(p);
            v.setVariationCategory("color");
            v.setVariationValue(col);
            v.setActive(true);
            variationRepository.save(v);
        }

        redirectAttributes.addFlashAttribute("successMessage", "Product added: " + p.getProductName());
        return "redirect:/securelogin";
    }

    @PostMapping("/securelogin/orders/{orderId}/status")
    public String updateOrderStatus(@PathVariable Long orderId,
                                    @RequestParam OrderStatus status,
                                    RedirectAttributes redirectAttributes) {
        orderRepository.findById(orderId).ifPresent(order -> {
            order.setStatus(status);
            order.setUpdatedAt(LocalDateTime.now());
            orderRepository.save(order);
        });
        redirectAttributes.addFlashAttribute("successMessage", "Order status updated.");
        return "redirect:/securelogin";
    }

    @PostMapping("/securelogin/products/{productId}/delete")
    public String deleteProduct(@PathVariable Long productId, RedirectAttributes redirectAttributes) {
        productRepository.deleteById(productId);
        redirectAttributes.addFlashAttribute("successMessage", "Product deleted.");
        return "redirect:/securelogin";
    }
}
