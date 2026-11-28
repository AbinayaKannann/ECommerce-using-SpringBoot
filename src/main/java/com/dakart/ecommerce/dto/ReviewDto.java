package com.dakart.ecommerce.dto;

public class ReviewDto {
    private String subject;
    private String review;
    private double rating;

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getReview() { return review; }
    public void setReview(String review) { this.review = review; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
}
