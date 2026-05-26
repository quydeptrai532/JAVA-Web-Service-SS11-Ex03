package com.example.ex03.model;

import com.example.ex03.model.CartItem;

import java.util.ArrayList;
import java.util.List;

public class ShoppingCart {
    private String userId;
    private List<CartItem> items;
    private double totalPrice;

    public ShoppingCart(String userId) {
        this.userId = userId;
        this.items = new ArrayList<>();
        this.totalPrice = 0.0;
    }

    public String getUserId() { return userId; }
    public List<CartItem> getItems() { return items; }
    public void setItems(List<CartItem> items) { this.items = items; }
    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }
}