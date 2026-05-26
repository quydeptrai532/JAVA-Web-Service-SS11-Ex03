package com.example.ex03.repository;

import com.example.ex03.model.Product;

import java.util.Optional;

public interface ProductRepository {
    Optional<Product> findById(String id);
}