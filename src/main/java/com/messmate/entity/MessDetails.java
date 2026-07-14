package com.messmate.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "mess_details")
public class MessDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String messName;
    private String ownerName;
    private String email;
    private String phone;

    @Column(length = 1000)
    private String address;

    private String foodType;

    @Column(length = 2000)
    private String halfMenu;

    private Double halfDayPrice;

    private Double halfPrice;

    @Column(length = 2000)
    private String fullMenu;

    private Double fullDayPrice;

    private Double totalPrice;

    public MessDetails() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getMessName() {
        return messName;
    }

    public void setMessName(String messName) {
        this.messName = messName;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getFoodType() {
        return foodType;
    }

    public void setFoodType(String foodType) {
        this.foodType = foodType;
    }

    public String getHalfMenu() {
        return halfMenu;
    }

    public void setHalfMenu(String halfMenu) {
        this.halfMenu = halfMenu;
    }

    public Double getHalfDayPrice() {
        return halfDayPrice;
    }

    public void setHalfDayPrice(Double halfDayPrice) {
        this.halfDayPrice = halfDayPrice;
    }

    public Double getHalfPrice() {
        return halfPrice;
    }

    public void setHalfPrice(Double halfPrice) {
        this.halfPrice = halfPrice;
    }

    public String getFullMenu() {
        return fullMenu;
    }

    public void setFullMenu(String fullMenu) {
        this.fullMenu = fullMenu;
    }

    public Double getFullDayPrice() {
        return fullDayPrice;
    }

    public void setFullDayPrice(Double fullDayPrice) {
        this.fullDayPrice = fullDayPrice;
    }

    public Double getTotalPrice() {
        return totalPrice;
    }

    public void setTotalPrice(Double totalPrice) {
        this.totalPrice = totalPrice;
    }
}