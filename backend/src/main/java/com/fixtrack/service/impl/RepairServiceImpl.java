package com.fixtrack.service.impl;

import com.fixtrack.dto.Dtos.RepairRequest;
import com.fixtrack.dto.Dtos.RepairResponse;
import com.fixtrack.dto.Dtos.RepairUpdateRequest;
import com.fixtrack.entity.Product;
import com.fixtrack.entity.Repair;
import com.fixtrack.enumeration.RepairStatus;
import com.fixtrack.exception.FixTrackException;
import com.fixtrack.exception.RepairNotFoundException;
import com.fixtrack.repository.RepairRepository;
import com.fixtrack.service.ProductService;
import com.fixtrack.service.RepairService;
import com.fixtrack.util.ActivityLog;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class RepairServiceImpl implements RepairService {

    private final RepairRepository repairs;
    private final ProductService products;
    private final ActivityLog activityLog;

    public RepairServiceImpl(RepairRepository repairs, ProductService products, ActivityLog activityLog) {
        this.repairs = repairs;
        this.products = products;
        this.activityLog = activityLog;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RepairResponse> list(String email, Long productId) {
        Product product = products.findOwned(email, productId);
        return repairs.findByProductIdOrderByRepairDateDesc(product.getId()).stream()
                .map(this::map)
                .toList();
    }

    @Override
    @Transactional
    public RepairResponse add(String email, Long productId, RepairRequest request) {
        Product product = products.findOwned(email, productId);
        if (request.repairDate().isBefore(product.getPurchaseDate())) {
            throw new FixTrackException(HttpStatus.BAD_REQUEST, "Repair date cannot be before the purchase date");
        }
        RepairStatus status = request.status() == null ? RepairStatus.REPORTED : request.status();
        Repair repair = new Repair(
                product,
                request.repairDate(),
                request.description(),
                request.serviceCentre(),
                request.cost(),
                status
        );
        Repair saved = repairs.save(repair);
        activityLog.record(email, "Logged repair for " + product.getName() + " (" + status.getDisplayLabel() + ")");
        return map(saved);
    }

    @Override
    @Transactional
    public RepairResponse update(String email, Long repairId, RepairUpdateRequest request) {
        Repair repair = repairs.findByIdAndProductOwnerEmail(repairId, email)
                .orElseThrow(() -> new RepairNotFoundException("Repair not found with id: " + repairId));

        if (request.repairDate() != null) {
            if (request.repairDate().isBefore(repair.getProduct().getPurchaseDate())) {
                throw new FixTrackException(HttpStatus.BAD_REQUEST, "Repair date cannot be before the purchase date");
            }
            repair.setRepairDate(request.repairDate());
        }
        if (request.description() != null) {
            repair.setDescription(request.description());
        }
        if (request.serviceCentre() != null) {
            repair.setServiceCentre(request.serviceCentre());
        }
        if (request.cost() != null) {
            repair.setCost(request.cost());
        }
        repair.setStatus(request.status());
        activityLog.record(email, "Updated repair #" + repairId + " status to " + repair.getStatus().getDisplayLabel());
        return map(repair);
    }

    @Override
    @Transactional
    public void delete(String email, Long repairId) {
        Repair repair = repairs.findByIdAndProductOwnerEmail(repairId, email)
                .orElseThrow(() -> new RepairNotFoundException("Repair not found with id: " + repairId));
        repair.getProduct().getRepairs().remove(repair);
        activityLog.record(email, "Deleted repair #" + repairId);
    }

    private RepairResponse map(Repair r) {
        RepairStatus st = r.getStatus() == null ? RepairStatus.REPORTED : r.getStatus();
        return new RepairResponse(
                r.getId(),
                r.getRepairDate(),
                r.getDescription(),
                r.getServiceCentre(),
                r.getCost(),
                st,
                st.getDisplayLabel()
        );
    }
}
