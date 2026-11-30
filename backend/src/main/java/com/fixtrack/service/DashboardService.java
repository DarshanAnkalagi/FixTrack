package com.fixtrack.service;

import com.fixtrack.dto.Dtos.DashboardResponse;

public interface DashboardService {
    DashboardResponse build(String email);
}
