package com.dakart.ecommerce.controller;

import com.dakart.ecommerce.config.GlobalModelAttributes;
import com.dakart.ecommerce.dto.CartSummaryDto;
import com.dakart.ecommerce.dto.OrderFormDto;
import com.dakart.ecommerce.dto.PaymentRequestDto;
import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.Order;
import com.dakart.ecommerce.entity.OrderProduct;
import com.dakart.ecommerce.entity.Payment;
import com.dakart.ecommerce.service.CartService;
import com.dakart.ecommerce.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final CartService cartService;
    private final GlobalModelAttributes globalModelAttributes;

    public OrderController(OrderService orderService,
                           CartService cartService,
                           GlobalModelAttributes globalModelAttributes) {
        this.orderService = orderService;
        this.cartService = cartService;
        this.globalModelAttributes = globalModelAttributes;
    }

    @PostMapping({"/place_order", "/place_order/"})
    public String placeOrder(@Valid @ModelAttribute OrderFormDto orderForm,
                             BindingResult bindingResult,
                             HttpServletRequest request,
                             Model model) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return "redirect:/accounts/login";
        }
        CartSummaryDto summary = cartService.getCartSummary(user, request);
        if (summary.getCartItems().isEmpty()) {
            return "redirect:/store";
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("cartItems", summary.getCartItems());
            model.addAttribute("total", summary.getTotal());
            model.addAttribute("quantity", summary.getQuantity());
            model.addAttribute("tax", summary.getTax());
            model.addAttribute("grandTotal", summary.getGrandTotal());
            model.addAttribute("errorMessage", "Please fill in all required billing address fields.");
            return "store/checkout";
        }

        Order order = orderService.placeOrder(user, orderForm, summary, request.getRemoteAddr());
        model.addAttribute("order", order);
        model.addAttribute("cartItems", summary.getCartItems());
        model.addAttribute("total", summary.getTotal());
        model.addAttribute("tax", summary.getTax());
        model.addAttribute("grandTotal", summary.getGrandTotal());
        return "orders/payments";
    }

    @PostMapping({"/payments", "/payments/"})
    @ResponseBody
    public ResponseEntity<Map<String, String>> payments(@RequestBody PaymentRequestDto req) {
        Account user = globalModelAttributes.resolveCurrentUser();
        if (user == null) {
            return ResponseEntity.status(401).build();
        }
        Map<String, String> result = orderService.processPayment(user, req);
        return ResponseEntity.ok(result);
    }

    @GetMapping({"/order_complete", "/order_complete/"})
    public String orderComplete(@RequestParam("order_number") String orderNumber,
                                @RequestParam("payment_id") String transId,
                                Model model) {
        Optional<Order> orderOpt = orderService.getCompletedOrder(orderNumber);
        Optional<Payment> paymentOpt = orderService.getPaymentById(transId);
        if (orderOpt.isEmpty() || paymentOpt.isEmpty()) {
            return "redirect:/";
        }
        Order order = orderOpt.get();
        Payment payment = paymentOpt.get();
        List<OrderProduct> orderedProducts = orderService.getOrderProducts(order.getId());
        double subtotal = orderedProducts.stream()
                .mapToDouble(i -> i.getProductPrice() * i.getQuantity())
                .sum();

        model.addAttribute("order", order);
        model.addAttribute("orderedProducts", orderedProducts);
        model.addAttribute("orderNumber", order.getOrderNumber());
        model.addAttribute("transID", payment.getPaymentId());
        model.addAttribute("payment", payment);
        model.addAttribute("subtotal", subtotal);
        return "orders/order_complete";
    }
}
