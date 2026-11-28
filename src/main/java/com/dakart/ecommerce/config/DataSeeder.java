package com.dakart.ecommerce.config;

import com.dakart.ecommerce.entity.*;
import com.dakart.ecommerce.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final VariationRepository variationRepository;
    private final AccountRepository accountRepository;
    private final UserProfileRepository userProfileRepository;
    private final ReviewRatingRepository reviewRatingRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(CategoryRepository categoryRepository,
                      ProductRepository productRepository,
                      VariationRepository variationRepository,
                      AccountRepository accountRepository,
                      UserProfileRepository userProfileRepository,
                      ReviewRatingRepository reviewRatingRepository,
                      PasswordEncoder passwordEncoder) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.variationRepository = variationRepository;
        this.accountRepository = accountRepository;
        this.userProfileRepository = userProfileRepository;
        this.reviewRatingRepository = reviewRatingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Account admin = seedAccounts();
        seedCatalog(admin);
    }

    private Account seedAccounts() {
        Account admin = accountRepository.findByEmailIgnoreCase("abi123@gmail.com").orElseGet(() -> {
            Account a = new Account();
            a.setFirstName("Abinaya");
            a.setLastName("K");
            a.setUsername("abi123");
            a.setEmail("abi123@gmail.com");
            a.setPhoneNumber("+91-9874561230");
            a.setPassword(passwordEncoder.encode("admin123"));
            a.setActive(true);
            a.setAdmin(true);
            a.setStaff(true);
            a.setSuperadmin(true);
            a.setDateJoined(LocalDateTime.now());
            a.setLastLogin(LocalDateTime.now());
            return accountRepository.save(a);
        });
        ensureProfile(admin, "12 MG Road", "RS Puram", "Coimbatore", "Tamil Nadu", "India");

        Account customer = accountRepository.findByEmailIgnoreCase("abishree2511@gmail.com").orElseGet(() -> {
            Account c = new Account();
            c.setFirstName("Dhanush");
            c.setLastName("Kumar");
            c.setUsername("dhanush");
            c.setEmail("abishree2511@gmail.com");
            c.setPhoneNumber("+91-9894972027");
            c.setPassword(passwordEncoder.encode("demo123"));
            c.setActive(true);
            c.setDateJoined(LocalDateTime.now());
            c.setLastLogin(LocalDateTime.now());
            return accountRepository.save(c);
        });
        ensureProfile(customer, "42 Anna Salai", "T Nagar", "Chennai", "Tamil Nadu", "India");

        return admin;
    }

    private void ensureProfile(Account account, String addr1, String addr2, String city, String state, String country) {
        if (userProfileRepository.findByUser(account).isEmpty()) {
            UserProfile profile = new UserProfile();
            profile.setUser(account);
            profile.setAddressLine1(addr1);
            profile.setAddressLine2(addr2);
            profile.setCity(city);
            profile.setState(state);
            profile.setCountry(country);
            profile.setProfilePicture("default/default-user.png");
            userProfileRepository.save(profile);
        }
    }

    private void seedCatalog(Account admin) {
        if (productRepository.count() > 0) {
            return;
        }

        Category dresses = categoryRepository.findBySlug("dresses").orElseGet(() -> {
            Category c = new Category();
            c.setCategoryName("Dresses");
            c.setSlug("dresses");
            c.setDescription("Curated ethnic kurtis, designer sarees, and contemporary dresses");
            c.setCatImage("photos/categories/1.jpg");
            return categoryRepository.save(c);
        });

        List<ProductSeed> seeds = List.of(
                new ProductSeed("Cotten Kurti", "cotten_kurti",
                        "Breathable handloom cotton kurti with tailored silhouette for everyday elegance.",
                        800, "photos/products/dress6.jpg", 50),
                new ProductSeed("Long Kurti", "women",
                        "Graceful floor-length kurti crafted from lightweight blended fabric.",
                        550, "photos/products/dress1_hsWO1Vq.jpg", 50),
                new ProductSeed("Kurti", "kurti",
                        "Classic casual kurti featuring intricate neckline detailing and soft drape.",
                        800, "photos/products/dress7.jpg", 50),
                new ProductSeed("Long Sleeve Kurti", "longsleevekurti",
                        "Statement long-sleeve festive kurti with subtle woven accents.",
                        1000, "photos/products/dress8.jpg", 50),
                new ProductSeed("Cotten Saree", "saree1",
                        "Crisp artisanal cotton saree with rich contrast border and pallu.",
                        1200, "photos/products/dress2.jpg", 50),
                new ProductSeed("Cotten White Saree", "saree2",
                        "Pristine ivory-white cotton saree designed for timeless grace and comfort.",
                        2000, "photos/products/dress4.jpg", 50),
                new ProductSeed("Silk Saree", "saree3",
                        "Lustrous pure-feel silk saree woven for weddings and celebrations.",
                        1800, "photos/products/dress5.jpg", 50),
                new ProductSeed("Elegent Green Saree", "saree4",
                        "Emerald green designer saree with refined zari border finish.",
                        2500, "photos/products/dress3.jpg", 50),
                new ProductSeed("Traditional Half Saree", "wome",
                        "Heritage half saree ensemble blending vibrant colors and classic craftsmanship.",
                        1500, "photos/products/dress10.jpg", 50)
        );

        List<String> sizes = List.of("S", "M", "L", "XL", "XXL");
        List<String> colors = List.of("black", "white", "blue", "green");

        for (ProductSeed s : seeds) {
            Product p = new Product();
            p.setProductName(s.name);
            p.setSlug(s.slug);
            p.setDescription(s.description);
            p.setPrice(s.price);
            p.setImages(s.image);
            p.setStock(s.stock);
            p.setAvailable(true);
            p.setCategory(dresses);
            p.setCreatedDate(LocalDateTime.now());
            p.setModifiedDate(LocalDateTime.now());
            p = productRepository.save(p);

            for (String sz : sizes) {
                Variation v = new Variation();
                v.setProduct(p);
                v.setVariationCategory("size");
                v.setVariationValue(sz);
                v.setActive(true);
                variationRepository.save(v);
            }
            for (String col : colors) {
                Variation v = new Variation();
                v.setProduct(p);
                v.setVariationCategory("color");
                v.setVariationValue(col);
                v.setActive(true);
                variationRepository.save(v);
            }

            if ("saree2".equals(s.slug)) {
                ReviewRating r = new ReviewRating();
                r.setProduct(p);
                r.setUser(admin);
                r.setSubject("Good");
                r.setReview("Superb fabric quality and vibrant drape. Highly recommended!");
                r.setRating(5.0);
                r.setIp("127.0.0.1");
                r.setStatus(true);
                reviewRatingRepository.save(r);
            }
        }
    }

    private record ProductSeed(String name, String slug, String description, int price, String image, int stock) {}
}
