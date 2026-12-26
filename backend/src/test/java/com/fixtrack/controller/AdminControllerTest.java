package com.fixtrack.controller;

import com.fixtrack.dto.ApiResponse;
import com.fixtrack.dto.Dtos.AdminStorageUsageResponse;
import com.fixtrack.exception.FixTrackException;
import com.fixtrack.service.AdminMonitoringService;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminControllerTest {

    private final AdminMonitoringService service = mock(AdminMonitoringService.class);

    @Test
    void returns503WhenAdminKeyIsNotConfigured() {
        AdminController controller = new AdminController(service, "");
        FixTrackException ex = assertThrows(FixTrackException.class, () -> controller.storageUsage("anything"));
        assertEquals(503, ex.getStatus().value());
    }

    @Test
    void returns401WhenAdminKeyMissingOrIncorrect() {
        AdminController controller = new AdminController(service, "super-secret-admin-key");
        FixTrackException missing = assertThrows(FixTrackException.class, () -> controller.storageUsage(null));
        assertEquals(401, missing.getStatus().value());

        FixTrackException wrong = assertThrows(FixTrackException.class, () -> controller.storageUsage("wrong-key"));
        assertEquals(401, wrong.getStatus().value());
    }

    @Test
    void returnsUsageWhenAdminKeyMatches() {
        AdminStorageUsageResponse mockUsage = new AdminStorageUsageResponse(
                3, 100, 12, 18, 2_000_000L, 2_147_483_648L, 2_145_483_648L, 0.1,
                20, 2_097_152L, "NEON_S3", "fixtrack-private", true, List.of());
        when(service.getStorageUsage()).thenReturn(mockUsage);

        AdminController controller = new AdminController(service, "super-secret-admin-key");
        ApiResponse<AdminStorageUsageResponse> res = controller.storageUsage("super-secret-admin-key");

        assertTrue(res.isSuccess());
        assertEquals(3, res.getData().totalUsers());
        assertEquals("NEON_S3", res.getData().storageProvider());
    }
}
