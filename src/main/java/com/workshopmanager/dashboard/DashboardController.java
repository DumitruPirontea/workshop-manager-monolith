package com.workshopmanager.dashboard;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class DashboardController {

    private final DashboardService dashboard;

    @GetMapping("/api/dashboard")
    DashboardService.Summary get() {
        return dashboard.summary();
    }
}
