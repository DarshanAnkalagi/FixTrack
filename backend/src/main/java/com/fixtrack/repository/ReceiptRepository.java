package com.fixtrack.repository;

import com.fixtrack.entity.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    interface UserStorageProjection {
        Long getUserId();
        String getEmail();
        String getName();
        long getDocumentCount();
        long getUsedBytes();
    }

    List<Receipt> findByProductIdOrderByUploadedAtDesc(Long productId);

    Optional<Receipt> findByIdAndProductOwnerEmail(Long id, String email);

    long countByProductOwnerEmail(String email);

    @Query("SELECT COALESCE(SUM(r.size), 0) FROM Receipt r WHERE r.product.owner.email = :email")
    long sumSizeByOwnerEmail(@Param("email") String email);

    @Query("SELECT COALESCE(SUM(r.size), 0) FROM Receipt r")
    long sumTotalSize();

    @Query("""
            SELECT r.product.owner.id AS userId,
                   r.product.owner.email AS email,
                   r.product.owner.name AS name,
                   COUNT(r) AS documentCount,
                   COALESCE(SUM(r.size), 0) AS usedBytes
            FROM Receipt r
            GROUP BY r.product.owner.id, r.product.owner.email, r.product.owner.name
            ORDER BY COALESCE(SUM(r.size), 0) DESC
            """)
    List<UserStorageProjection> summarizeUsageByUser();
}
