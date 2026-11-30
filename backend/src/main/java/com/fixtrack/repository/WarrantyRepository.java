package com.fixtrack.repository;

import com.fixtrack.entity.Warranty;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface WarrantyRepository extends JpaRepository<Warranty, Long> {
    Optional<Warranty> findByProductIdAndProductOwnerEmail(Long productId, String email);
}
