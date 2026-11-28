package com.dakart.ecommerce;

import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.Order;
import com.dakart.ecommerce.entity.Product;
import com.dakart.ecommerce.repository.AccountRepository;
import com.dakart.ecommerce.repository.CategoryRepository;
import com.dakart.ecommerce.repository.OrderRepository;
import com.dakart.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:dakart_test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL"
})
@AutoConfigureMockMvc
class DakartApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Test
    void seededCatalogAndPagesRender() throws Exception {
        assertThat(categoryRepository.count()).isGreaterThanOrEqualTo(1);
        assertThat(productRepository.count()).isEqualTo(9);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cotten Kurti")))
                .andExpect(content().string(containsString("Silk Saree")));

        mockMvc.perform(get("/store"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Our Store")));

        mockMvc.perform(get("/store/category/dresses"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Dresses")));

        mockMvc.perform(get("/store/search").param("keyword", "Saree"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Silk Saree")));

        mockMvc.perform(get("/store/category/dresses/cotten_kurti"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cotten Kurti")))
                .andExpect(content().string(containsString("Add to Cart")));
    }

    @Test
    void apiEndpointsWork() throws Exception {
        Product product = productRepository.findBySlug("cotten_kurti").orElseThrow();
        mockMvc.perform(get("/api/products/" + product.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cotten Kurti"))
                .andExpect(jsonPath("$.colors").isArray())
                .andExpect(jsonPath("$.sizes").isArray());

        mockMvc.perform(get("/api/search/suggest").param("keyword", "Kurti"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").exists());
    }

    @Test
    void endToEndGuestCartLoginMergeCheckoutPaymentAndReview() throws Exception {
        Product kurti = productRepository.findBySlug("cotten_kurti").orElseThrow();
        int initialStock = kurti.getStock();

        // 1. Guest adds product to cart
        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/cart/add_cart/" + kurti.getId())
                        .session(session)
                        .with(csrf())
                        .param("color", "black")
                        .param("size", "m"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));

        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cotten Kurti")))
                .andExpect(content().string(containsString("816.00"))); // 800 + 2% tax = 816

        // 2. Register a new user & activate via token
        mockMvc.perform(post("/accounts/register")
                        .session(session)
                        .with(csrf())
                        .param("firstName", "Test")
                        .param("lastName", "Buyer")
                        .param("email", "testbuyer@example.com")
                        .param("phoneNumber", "9998887776")
                        .param("password", "secret123")
                        .param("confirmPassword", "secret123"))
                .andExpect(status().is3xxRedirection());

        Account newUser = accountRepository.findByEmailIgnoreCase("testbuyer@example.com").orElseThrow();
        assertThat(newUser.isActive()).isFalse();

        String uidb64 = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(newUser.getId().toString().getBytes());
        mockMvc.perform(get("/accounts/activate/" + uidb64 + "/" + newUser.getVerificationToken()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/login"));

        newUser = accountRepository.findByEmailIgnoreCase("testbuyer@example.com").orElseThrow();
        assertThat(newUser.isActive()).isTrue();

        // 3. Login with the same session -> guest cart merges to user!
        mockMvc.perform(post("/accounts/login")
                        .session(session)
                        .with(csrf())
                        .param("email", "testbuyer@example.com")
                        .param("password", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/dashboard"));

        // Verify cart item is still present after login
        mockMvc.perform(get("/cart/checkout").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Billing Address")))
                .andExpect(content().string(containsString("Cotten Kurti")));

        // 4. Place Order
        mockMvc.perform(post("/orders/place_order")
                        .session(session)
                        .with(csrf())
                        .param("firstName", "Test")
                        .param("lastName", "Buyer")
                        .param("phone", "9998887776")
                        .param("email", "testbuyer@example.com")
                        .param("addressLine1", "100 Main St")
                        .param("addressLine2", "Apt 2")
                        .param("city", "Chennai")
                        .param("state", "TN")
                        .param("country", "India")
                        .param("orderNote", "Leave at door"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Review Your Order and Make Payment")));

        Order placedOrder = orderRepository.findAll().stream()
                .filter(o -> "testbuyer@example.com".equals(o.getEmail()))
                .findFirst().orElseThrow();

        // 5. Complete Payment via JSON endpoint
        String payload = String.format(
                "{\"orderID\":\"%s\",\"transID\":\"TRANS-12345\",\"payment_method\":\"PayPal\",\"status\":\"COMPLETED\"}",
                placedOrder.getOrderNumber()
        );
        mockMvc.perform(post("/orders/payments")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order_number").value(placedOrder.getOrderNumber()))
                .andExpect(jsonPath("$.transID").value("TRANS-12345"));

        // Verify stock decremented and order marked ordered
        Product updatedKurti = productRepository.findById(kurti.getId()).orElseThrow();
        assertThat(updatedKurti.getStock()).isEqualTo(initialStock - 1);

        // 6. Order Complete page & My Orders page
        mockMvc.perform(get("/orders/order_complete")
                        .session(session)
                        .param("order_number", placedOrder.getOrderNumber())
                        .param("payment_id", "TRANS-12345"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Payment Successful")));

        mockMvc.perform(get("/accounts/my_orders").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(placedOrder.getOrderNumber())));

        // 7. Regular user cannot access /securelogin
        mockMvc.perform(get("/securelogin").session(session))
                .andExpect(status().isForbidden());

        // 8. Submit review & update review
        mockMvc.perform(post("/store/submit_review/" + kurti.getId())
                        .session(session)
                        .with(csrf())
                        .param("rating", "4.5")
                        .param("subject", "Lovely cotton")
                        .param("review", "Fits great!"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/store/submit_review/" + kurti.getId())
                        .session(session)
                        .with(csrf())
                        .param("rating", "5.0")
                        .param("subject", "Updated title")
                        .param("review", "Even better after washing!"))
                .andExpect(status().is3xxRedirection());

        // 9. Dashboard, Edit Profile, Change Password, Order Detail
        mockMvc.perform(get("/accounts/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Test Buyer")));

        mockMvc.perform(get("/accounts/order_detail/" + placedOrder.getOrderNumber()).session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(placedOrder.getOrderNumber())));

        mockMvc.perform(post("/accounts/edit_profile")
                        .session(session)
                        .with(csrf())
                        .param("firstName", "Test")
                        .param("lastName", "BuyerUpdated")
                        .param("phoneNumber", "9998887776")
                        .param("addressLine1", "100 Main St")
                        .param("city", "Chennai")
                        .param("state", "TN")
                        .param("country", "India"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/edit_profile"));

        mockMvc.perform(post("/accounts/change_password")
                        .session(session)
                        .with(csrf())
                        .param("current_password", "secret123")
                        .param("new_password", "newsecret123")
                        .param("confirm_password", "newsecret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/change_password"));
    }

    @Test
    void cartVariationSplittingDecrementAndForgotPasswordFlow() throws Exception {
        Product kurti = productRepository.findBySlug("cotten_kurti").orElseThrow();
        MockHttpSession guest = new MockHttpSession();

        // Add same product twice with same variations -> qty 2
        mockMvc.perform(post("/cart/add_cart/" + kurti.getId())
                        .session(guest).with(csrf())
                        .param("color", "black").param("size", "m"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/cart/add_cart/" + kurti.getId())
                        .session(guest).with(csrf())
                        .param("color", "black").param("size", "m"))
                .andExpect(status().is3xxRedirection());

        // Add same product with different color -> separate line item
        mockMvc.perform(post("/cart/add_cart/" + kurti.getId())
                        .session(guest).with(csrf())
                        .param("color", "blue").param("size", "m"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/cart").session(guest))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2448.00"))); // 3 * 800 = 2400 + 2% (48) = 2448

        // Forgot password flow for seeded customer
        mockMvc.perform(post("/accounts/forgotPassword")
                        .with(csrf())
                        .param("email", "abishree2511@gmail.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/login"));

        Account customer = accountRepository.findByEmailIgnoreCase("abishree2511@gmail.com").orElseThrow();
        String uidb64 = java.util.Base64.getUrlEncoder().withoutPadding()
                .encodeToString(customer.getId().toString().getBytes());

        MockHttpSession resetSession = new MockHttpSession();
        mockMvc.perform(get("/accounts/resetpassword_validate/" + uidb64 + "/" + customer.getResetPasswordToken())
                        .session(resetSession))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/resetPassword"));

        mockMvc.perform(post("/accounts/resetPassword")
                        .session(resetSession)
                        .with(csrf())
                        .param("password", "demo123")
                        .param("confirm_password", "demo123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/accounts/login"));
    }

    @Test
    void adminConsoleWorksForAdmin() throws Exception {
        MockHttpSession adminSession = new MockHttpSession();
        mockMvc.perform(post("/accounts/login")
                        .session(adminSession)
                        .with(csrf())
                        .param("email", "abi123@gmail.com")
                        .param("password", "admin123"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/securelogin").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("DAKART Admin Console")));

        mockMvc.perform(get("/admin"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Site Administration")));
    }

    @Test
    void staticAndMediaResourcesServeCorrectly() throws Exception {
        mockMvc.perform(get("/css/dakart-modern.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("--dk-primary")))
                .andExpect(content().string(containsString("--lg-blur")));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dk-liquid-bg")));

        mockMvc.perform(get("/js/dakart-modern.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dkSearchInput")));

        mockMvc.perform(get("/images/banners/cover.jpg"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/images/logo1.png"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/media/photos/products/dress6.jpg"))
                .andExpect(status().isOk());
    }
}
