package com.fixtrack.controller;

import com.fixtrack.dto.ApiResponse;
import com.fixtrack.dto.Dtos.RepairRequest;
import com.fixtrack.dto.Dtos.RepairResponse;
import com.fixtrack.dto.Dtos.RepairUpdateRequest;
import com.fixtrack.service.RepairService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
@RequestMapping("/api")
public class RepairController {

    private final RepairService repairService;

    public RepairController(RepairService repairService) {
        this.repairService = repairService;
    }

    @GetMapping("/products/{pid}/repairs")
    public ApiResponse<List<RepairResponse>> list(Authentication auth, @PathVariable Long pid) {
        return ApiResponse.ok(repairService.list(auth.getName(), pid));
    }

    @PostMapping("/products/{pid}/repairs")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<RepairResponse> add(Authentication auth, @PathVariable Long pid,
                                           @Valid @RequestBody RepairRequest request) {
        return ApiResponse.ok("Repair added", repairService.add(auth.getName(), pid, request));
    }

    @PutMapping("/repairs/{id}")
    public ApiResponse<RepairResponse> update(Authentication auth, @PathVariable Long id,
                                              @Valid @RequestBody RepairUpdateRequest request) {
        return ApiResponse.ok("Repair updated", repairService.update(auth.getName(), id, request));
    }

    @DeleteMapping("/repairs/{id}")
    public ApiResponse<Void> delete(Authentication auth, @PathVariable Long id) {
        repairService.delete(auth.getName(), id);
        return ApiResponse.ok("Repair deleted", null);
    }
}
