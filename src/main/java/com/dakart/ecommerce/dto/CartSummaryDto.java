package com.dakart.ecommerce.dto;

import com.dakart.ecommerce.entity.CartItem;
import java.util.List;

public class CartSummaryDto {
    private List<CartItem> cartItems;
    private double total;
    private int quantity;
    private double tax;
    private double grandTotal;

    public CartSummaryDto(List<CartItem> cartItems, double total, int quantity, double tax, double grandTotal) {
        this.cartItems = cartItems;
        this.total = total;
        this.quantity = quantity;
        this.tax = tax;
        this.grandTotal = grandTotal;
    }

    public List<CartItem> getCartItems() { return cartItems; }
    public double getTotal() { return total; }
    public int getQuantity() { return quantity; }
    public double getTax() { return tax; }
    public double getGrandTotal() { return grandTotal; }
}
