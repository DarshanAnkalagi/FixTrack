package com.fixtrack.repository;

import com.fixtrack.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

// OOP: Interfaces & inheritance - extends Spring Data JpaRepository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByOwnerEmailOrderByIdDesc(String email);
    Optional<Product> findByIdAndOwnerEmail(Long id, String email);
}
