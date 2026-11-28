package com.dakart.ecommerce.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "accounts_userprofile")
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private Account user;

    @Column(length = 100)
    private String addressLine1 = "";

    @Column(length = 100)
    private String addressLine2 = "";

    @Column(length = 255)
    private String profilePicture = "default/default-user.png";

    @Column(length = 50)
    private String city = "";

    @Column(length = 50)
    private String state = "";

    @Column(length = 50)
    private String country = "";

    public UserProfile() {
    }

    public String fullAddress() {
        String a1 = addressLine1 != null ? addressLine1 : "";
        String a2 = addressLine2 != null ? addressLine2 : "";
        return (a1 + " " + a2).trim();
    }

    public String getProfilePictureUrl() {
        if (profilePicture == null || profilePicture.isBlank() || profilePicture.equals("default/default-user.png")) {
            return "/images/avatars/avatar1.jpg";
        }
        if (profilePicture.startsWith("/") || profilePicture.startsWith("http")) {
            return profilePicture;
        }
        return "/media/" + profilePicture;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Account getUser() {
        return user;
    }

    public void setUser(Account user) {
        this.user = user;
    }

    public String getAddressLine1() {
        return addressLine1;
    }

    public void setAddressLine1(String addressLine1) {
        this.addressLine1 = addressLine1;
    }

    public String getAddressLine2() {
        return addressLine2;
    }

    public void setAddressLine2(String addressLine2) {
        this.addressLine2 = addressLine2;
    }

    public String getProfilePicture() {
        return profilePicture;
    }

    public void setProfilePicture(String profilePicture) {
        this.profilePicture = profilePicture;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }
}
