package com.fixtrack.service;

import com.fixtrack.dto.Dtos.RepairRequest;
import com.fixtrack.dto.Dtos.RepairResponse;
import com.fixtrack.dto.Dtos.RepairUpdateRequest;
import java.util.List;

public interface RepairService {
    List<RepairResponse> list(String email, Long productId);
    RepairResponse add(String email, Long productId, RepairRequest request);
    RepairResponse update(String email, Long repairId, RepairUpdateRequest request);
    void delete(String email, Long repairId);
}
