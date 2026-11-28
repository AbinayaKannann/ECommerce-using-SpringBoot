package com.dakart.ecommerce.controller;

import com.dakart.ecommerce.entity.Product;
import com.dakart.ecommerce.service.StoreService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class HomeController {

    private final StoreService storeService;

    public HomeController(StoreService storeService) {
        this.storeService = storeService;
    }

    @GetMapping({"/", "/home"})
    public String home(Model model) {
        List<Product> products = storeService.getHomeProducts();
        model.addAttribute("products", products);
        return "home";
    }
}
