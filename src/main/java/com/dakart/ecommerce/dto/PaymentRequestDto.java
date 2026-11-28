package com.dakart.ecommerce.dto;

public class PaymentRequestDto {
    private String orderID;
    private String transID;
    private String payment_method;
    private String status;

    public String getOrderID() { return orderID; }
    public void setOrderID(String orderID) { this.orderID = orderID; }

    public String getTransID() { return transID; }
    public void setTransID(String transID) { this.transID = transID; }

    public String getPayment_method() { return payment_method; }
    public void setPayment_method(String payment_method) { this.payment_method = payment_method; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
