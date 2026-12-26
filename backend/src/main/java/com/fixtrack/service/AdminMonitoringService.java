package com.fixtrack.service;

import com.fixtrack.dto.Dtos.AdminStorageUsageResponse;

public interface AdminMonitoringService {
    AdminStorageUsageResponse getStorageUsage();
}
