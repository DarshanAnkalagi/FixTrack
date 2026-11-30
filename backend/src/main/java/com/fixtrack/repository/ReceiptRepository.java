package com.fixtrack.repository;

import com.fixtrack.entity.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    List<Receipt> findByProductIdOrderByUploadedAtDesc(Long productId);
    Optional<Receipt> findByIdAndProductOwnerEmail(Long id, String email);
}
