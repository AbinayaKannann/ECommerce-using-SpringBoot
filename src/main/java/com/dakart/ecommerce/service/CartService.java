package com.dakart.ecommerce.service;

import com.dakart.ecommerce.dto.CartSummaryDto;
import com.dakart.ecommerce.entity.*;
import com.dakart.ecommerce.repository.CartItemRepository;
import com.dakart.ecommerce.repository.CartRepository;
import com.dakart.ecommerce.repository.ProductRepository;
import com.dakart.ecommerce.repository.VariationRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CartService {

    public static final String SESSION_CART_ID = "DAKART_CART_ID";

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final VariationRepository variationRepository;

    public CartService(CartRepository cartRepository,
                       CartItemRepository cartItemRepository,
                       ProductRepository productRepository,
                       VariationRepository variationRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.variationRepository = variationRepository;
    }

    public String getOrCreateCartId(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        Object existing = session.getAttribute(SESSION_CART_ID);
        if (existing != null) {
            return existing.toString();
        }
        String cartId = session.getId();
        session.setAttribute(SESSION_CART_ID, cartId);
        return cartId;
    }

    public String getExistingCartId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object existing = session.getAttribute(SESSION_CART_ID);
        return existing != null ? existing.toString() : session.getId();
    }

    public List<Variation> extractVariations(Product product, Map<String, String> params) {
        List<Variation> selected = new ArrayList<>();
        if (params == null) {
            return selected;
        }
        for (Map.Entry<String, String> entry : params.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || value == null || value.isBlank() || "_csrf".equals(key)) {
                continue;
            }
            variationRepository
                    .findFirstByProductAndVariationCategoryIgnoreCaseAndVariationValueIgnoreCase(product, key.trim(), value.trim())
                    .ifPresent(selected::add);
        }
        return selected;
    }

    private Set<Long> variationIdSet(List<Variation> variations) {
        if (variations == null || variations.isEmpty()) {
            return Collections.emptySet();
        }
        return variations.stream().map(Variation::getId).collect(Collectors.toSet());
    }

    @Transactional
    public void addToCart(Long productId, Account user, HttpServletRequest request, Map<String, String> params) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        List<Variation> productVariations = extractVariations(product, params);
        Set<Long> targetVarIds = variationIdSet(productVariations);

        if (user != null) {
            List<CartItem> existingItems = cartItemRepository.findByProductAndUser(product, user);
            for (CartItem item : existingItems) {
                if (variationIdSet(item.getVariations()).equals(targetVarIds)) {
                    item.setQuantity(item.getQuantity() + 1);
                    item.setActive(true);
                    cartItemRepository.save(item);
                    return;
                }
            }
            CartItem newItem = new CartItem();
            newItem.setProduct(product);
            newItem.setUser(user);
            newItem.setQuantity(1);
            newItem.setActive(true);
            newItem.setVariations(new ArrayList<>(productVariations));
            cartItemRepository.save(newItem);
        } else {
            String cartId = getOrCreateCartId(request);
            Cart cart = cartRepository.findByCartId(cartId).orElseGet(() -> {
                Cart c = new Cart();
                c.setCartId(cartId);
                return cartRepository.save(c);
            });

            List<CartItem> existingItems = cartItemRepository.findByProductAndCart(product, cart);
            for (CartItem item : existingItems) {
                if (variationIdSet(item.getVariations()).equals(targetVarIds)) {
                    item.setQuantity(item.getQuantity() + 1);
                    item.setActive(true);
                    cartItemRepository.save(item);
                    return;
                }
            }
            CartItem newItem = new CartItem();
            newItem.setProduct(product);
            newItem.setCart(cart);
            newItem.setQuantity(1);
            newItem.setActive(true);
            newItem.setVariations(new ArrayList<>(productVariations));
            cartItemRepository.save(newItem);
        }
    }

    @Transactional
    public void decrementCartItem(Long productId, Long cartItemId, Account user, HttpServletRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        Optional<CartItem> optItem;
        if (user != null) {
            optItem = cartItemRepository.findByIdAndProductAndUser(cartItemId, product, user);
        } else {
            String cartId = getExistingCartId(request);
            if (cartId == null) return;
            Optional<Cart> cartOpt = cartRepository.findByCartId(cartId);
            if (cartOpt.isEmpty()) return;
            optItem = cartItemRepository.findByIdAndProductAndCart(cartItemId, product, cartOpt.get());
        }
        optItem.ifPresent(item -> {
            if (item.getQuantity() > 1) {
                item.setQuantity(item.getQuantity() - 1);
                cartItemRepository.save(item);
            } else {
                cartItemRepository.delete(item);
            }
        });
    }

    @Transactional
    public void removeCartItem(Long productId, Long cartItemId, Account user, HttpServletRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        Optional<CartItem> optItem;
        if (user != null) {
            optItem = cartItemRepository.findByIdAndProductAndUser(cartItemId, product, user);
        } else {
            String cartId = getExistingCartId(request);
            if (cartId == null) return;
            Optional<Cart> cartOpt = cartRepository.findByCartId(cartId);
            if (cartOpt.isEmpty()) return;
            optItem = cartItemRepository.findByIdAndProductAndCart(cartItemId, product, cartOpt.get());
        }
        optItem.ifPresent(cartItemRepository::delete);
    }

    @Transactional(readOnly = true)
    public CartSummaryDto getCartSummary(Account user, HttpServletRequest request) {
        List<CartItem> cartItems = Collections.emptyList();
        if (user != null) {
            cartItems = cartItemRepository.findByUserAndIsActiveTrueOrderByIdAsc(user);
        } else {
            String cartId = getExistingCartId(request);
            if (cartId != null) {
                Optional<Cart> cartOpt = cartRepository.findByCartId(cartId);
                if (cartOpt.isPresent()) {
                    cartItems = cartItemRepository.findByCartAndIsActiveTrueOrderByIdAsc(cartOpt.get());
                }
            }
        }

        double total = 0.0;
        int quantity = 0;
        for (CartItem item : cartItems) {
            total += item.getProduct().getPrice() * item.getQuantity();
            quantity += item.getQuantity();
        }
        double tax = Math.round(((2.0 * total) / 100.0) * 100.0) / 100.0;
        double grandTotal = Math.round((total + tax) * 100.0) / 100.0;
        return new CartSummaryDto(cartItems, total, quantity, tax, grandTotal);
    }

    @Transactional(readOnly = true)
    public int getCartCount(Account user, HttpServletRequest request) {
        List<CartItem> items;
        if (user != null) {
            items = cartItemRepository.findByUser(user);
        } else {
            String cartId = getExistingCartId(request);
            if (cartId == null) return 0;
            Optional<Cart> cartOpt = cartRepository.findByCartId(cartId);
            if (cartOpt.isEmpty()) return 0;
            items = cartItemRepository.findByCart(cartOpt.get());
        }
        int count = 0;
        for (CartItem item : items) {
            count += item.getQuantity();
        }
        return count;
    }

    @Transactional(readOnly = true)
    public boolean isProductInCart(Product product, Account user, HttpServletRequest request) {
        if (user != null) {
            return cartItemRepository.existsByUserAndProduct(user, product);
        }
        String cartId = getExistingCartId(request);
        if (cartId == null) return false;
        return cartRepository.findByCartId(cartId)
                .map(cart -> cartItemRepository.existsByCartAndProduct(cart, product))
                .orElse(false);
    }

    @Transactional
    public void mergeGuestCartToUser(HttpServletRequest request, Account user) {
        String cartId = getExistingCartId(request);
        if (cartId == null || user == null) {
            return;
        }
        Optional<Cart> cartOpt = cartRepository.findByCartId(cartId);
        if (cartOpt.isEmpty()) {
            return;
        }
        List<CartItem> guestItems = cartItemRepository.findByCart(cartOpt.get());
        if (guestItems.isEmpty()) {
            return;
        }

        List<CartItem> userItems = cartItemRepository.findByUser(user);
        for (CartItem guestItem : guestItems) {
            Set<Long> guestVarIds = variationIdSet(guestItem.getVariations());
            CartItem matchingUserItem = null;
            for (CartItem userItem : userItems) {
                if (userItem.getProduct().getId().equals(guestItem.getProduct().getId())
                        && variationIdSet(userItem.getVariations()).equals(guestVarIds)) {
                    matchingUserItem = userItem;
                    break;
                }
            }
            if (matchingUserItem != null) {
                matchingUserItem.setQuantity(matchingUserItem.getQuantity() + guestItem.getQuantity());
                cartItemRepository.save(matchingUserItem);
                cartItemRepository.delete(guestItem);
            } else {
                guestItem.setUser(user);
                guestItem.setCart(null);
                cartItemRepository.save(guestItem);
            }
        }
    }
}
