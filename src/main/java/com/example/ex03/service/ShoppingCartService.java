package com.example.ex03.service;

import com.example.ex03.model.CartItem;
import com.example.ex03.model.Product;
import com.example.ex03.model.ShoppingCart;
import com.example.ex03.repository.CartRepository;
import com.example.ex03.repository.ProductRepository;

import java.util.ArrayList;
import java.util.Optional;

public class ShoppingCartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    public void addProductToCart(String userId, String productId, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive");

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (product.getStock() < quantity) {
            throw new IllegalStateException("Insufficient stock");
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> {
                    ShoppingCart newCart = new ShoppingCart(userId);
                    newCart.setItems(new ArrayList<>());
                    return newCart;
                });

        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            int newQuantity = item.getQuantity() + quantity;
            if (product.getStock() < newQuantity) {
                throw new IllegalStateException("Insufficient stock");
            }
            item.setQuantity(newQuantity);
            item.setPrice(product.getPrice());
        } else {
            cart.getItems().add(new CartItem(productId, quantity, product.getPrice()));
        }

        recalculateTotal(cart);
        cartRepository.save(cart);
    }

    public void updateProductQuantity(String userId, String productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }

        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found"));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        if (product.getStock() < quantity) {
            throw new IllegalStateException("Insufficient stock");
        }

        CartItem itemToUpdate = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Product not in cart"));

        itemToUpdate.setQuantity(quantity);
        itemToUpdate.setPrice(product.getPrice()); // Cập nhật theo giá mới nhất

        recalculateTotal(cart);
        cartRepository.save(cart);
    }

    public void removeProductFromCart(String userId, String productId) {
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Cart not found"));

        cart.getItems().removeIf(item -> item.getProductId().equals(productId));
        recalculateTotal(cart);
        cartRepository.save(cart);
    }

    private void recalculateTotal(ShoppingCart cart) {
        double total = 0;
        for (CartItem item : cart.getItems()) {
            // Lấy lại giá mới nhất từ DB khi tính toán (trường hợp sản phẩm bị xóa thì bỏ qua)
            Optional<Product> productOpt = productRepository.findById(item.getProductId());
            if (productOpt.isPresent()) {
                item.setPrice(productOpt.get().getPrice());
                total += item.getPrice() * item.getQuantity();
            }
        }
        cart.setTotalPrice(total);
    }
}