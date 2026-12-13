package com.mepekena.mepe_kena.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "addresses")
class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private long userId;

    @Column(nullable = false, length = 100)
    private String recipientName;

    @Column(nullable = false, length = 32)
    private String phoneNumber;

    @Column(nullable = false, length = 255)
    private String streetAddress;

    @Column(nullable = false, length = 100)
    private String city;

    @Column(length = 20)
    private String postalCode;

    protected Address() {
    }

    Address(long userId) {
        this.userId = userId;
    }

    void update(String recipientName, String phoneNumber, String streetAddress, String city, String postalCode) {
        this.recipientName = recipientName.strip();
        this.phoneNumber = phoneNumber.strip();
        this.streetAddress = streetAddress.strip();
        this.city = city.strip();
        this.postalCode = postalCode == null || postalCode.isBlank() ? null : postalCode.strip();
    }

    Long id() {
        return id;
    }

    String recipientName() {
        return recipientName;
    }

    String phoneNumber() {
        return phoneNumber;
    }

    String streetAddress() {
        return streetAddress;
    }

    String city() {
        return city;
    }

    String postalCode() {
        return postalCode;
    }
}
