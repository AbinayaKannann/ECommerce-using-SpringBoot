package com.dakart.ecommerce.service;

import com.dakart.ecommerce.dto.CartSummaryDto;
import com.dakart.ecommerce.dto.OrderFormDto;
import com.dakart.ecommerce.dto.PaymentRequestDto;
import com.dakart.ecommerce.entity.*;
import com.dakart.ecommerce.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final OrderProductRepository orderProductRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final EmailService emailService;

    public OrderService(OrderRepository orderRepository,
                        PaymentRepository paymentRepository,
                        OrderProductRepository orderProductRepository,
                        CartItemRepository cartItemRepository,
                        ProductRepository productRepository,
                        EmailService emailService) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.orderProductRepository = orderProductRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.emailService = emailService;
    }

    @Transactional
    public Order placeOrder(Account user, OrderFormDto form, CartSummaryDto cartSummary, String remoteIp) {
        Order order = new Order();
        order.setUser(user);
        order.setFirstName(form.getFirstName().trim());
        order.setLastName(form.getLastName().trim());
        order.setPhone(form.getPhone().trim());
        order.setEmail(form.getEmail().trim());
        order.setAddressLine1(form.getAddressLine1().trim());
        order.setAddressLine2(form.getAddressLine2() != null ? form.getAddressLine2().trim() : "");
        order.setCountry(form.getCountry().trim());
        order.setState(form.getState().trim());
        order.setCity(form.getCity().trim());
        order.setOrderNote(form.getOrderNote() != null ? form.getOrderNote().trim() : "");
        order.setOrderTotal(cartSummary.getGrandTotal());
        order.setTax(cartSummary.getTax());
        order.setIp(remoteIp);
        order.setOrdered(false);
        order.setStatus(OrderStatus.New);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());

        order = orderRepository.save(order);
        String currentDate = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        order.setOrderNumber(currentDate + order.getId());
        return orderRepository.save(order);
    }

    @Transactional
    public Map<String, String> processPayment(Account user, PaymentRequestDto req) {
        Order order = orderRepository.findByUserAndIsOrderedFalseAndOrderNumber(user, req.getOrderID())
                .orElseThrow(() -> new IllegalArgumentException("Pending order not found: " + req.getOrderID()));

        Payment payment = new Payment();
        payment.setUser(user);
        payment.setPaymentId(req.getTransID());
        payment.setPaymentMethod(req.getPayment_method());
        payment.setAmountPaid(String.valueOf(order.getOrderTotal()));
        payment.setStatus(req.getStatus());
        payment.setCreatedAt(LocalDateTime.now());
        payment = paymentRepository.save(payment);

        order.setPayment(payment);
        order.setOrdered(true);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepository.save(order);

        List<CartItem> cartItems = cartItemRepository.findByUser(user);
        for (CartItem item : cartItems) {
            OrderProduct op = new OrderProduct();
            op.setOrder(order);
            op.setPayment(payment);
            op.setUser(user);
            op.setProduct(item.getProduct());
            op.setQuantity(item.getQuantity());
            op.setProductPrice(item.getProduct().getPrice().doubleValue());
            op.setOrdered(true);
            op.setVariations(new ArrayList<>(item.getVariations()));
            orderProductRepository.save(op);

            Product product = item.getProduct();
            int remaining = Math.max(0, product.getStock() - item.getQuantity());
            product.setStock(remaining);
            productRepository.save(product);
        }

        cartItemRepository.deleteByUser(user);

        String emailBody = String.format(
                "Hi %s,\n\nYOUR ORDER HAS BEEN RECEIVED\n\nOrder Number: %s\nTotal Paid: $%s\n",
                user.getFirstName(), order.getOrderNumber(), order.getOrderTotal()
        );
        emailService.sendEmail(user.getEmail(), "Thank you for your order!", emailBody);

        Map<String, String> response = new HashMap<>();
        response.put("order_number", order.getOrderNumber());
        response.put("transID", payment.getPaymentId());
        return response;
    }

    public Optional<Order> getCompletedOrder(String orderNumber) {
        return orderRepository.findByOrderNumberAndIsOrderedTrue(orderNumber);
    }

    public Optional<Payment> getPaymentById(String transId) {
        return paymentRepository.findByPaymentId(transId);
    }

    public List<OrderProduct> getOrderProducts(Long orderId) {
        return orderProductRepository.findByOrderId(orderId);
    }

    public List<Order> getUserOrders(Account user) {
        return orderRepository.findByUserAndIsOrderedTrueOrderByCreatedAtDesc(user);
    }

    public long countUserOrders(Account user) {
        return orderRepository.countByUserAndIsOrderedTrue(user);
    }
}
