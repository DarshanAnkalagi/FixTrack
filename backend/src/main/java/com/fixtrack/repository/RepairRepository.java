package com.fixtrack.repository;

import com.fixtrack.entity.Repair;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface RepairRepository extends JpaRepository<Repair, Long> {
    List<Repair> findByProductIdOrderByRepairDateDesc(Long productId);
    Optional<Repair> findByIdAndProductOwnerEmail(Long id, String email);
}
