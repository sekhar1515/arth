package com.expensetracker.analytics;

import com.expensetracker.auth.CurrentUser;
import com.expensetracker.common.ReadCache;

import java.time.Duration;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private static final Duration TTL = Duration.ofSeconds(60);

    private final DashboardService service;
    private final com.expensetracker.networth.InvestmentPlanService plans;
    private final ReadCache cache;

    public DashboardController(DashboardService service, com.expensetracker.networth.InvestmentPlanService plans, ReadCache cache) {
        this.service = service;
        this.plans = plans;
        this.cache = cache;
    }

    @GetMapping("/summary")
    public DashboardService.Summary summary(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        java.util.UUID userId = CurrentUser.id();
        plans.runDue(userId); // SIP/contribution debits due by today, so balances are current
        return cache.get(userId, "dashboard-summary:" + from + ":" + to, TTL, () -> service.summary(userId, from, to));
    }

    @GetMapping("/monthly")
    public List<DashboardService.MonthPoint> monthly(@RequestParam(defaultValue = "6") int months) {
        java.util.UUID userId = CurrentUser.id();
        return cache.get(userId, "dashboard-monthly:" + months, TTL, () -> service.monthly(userId, months));
    }

    @GetMapping("/daily")
    public List<DashboardService.DayPoint> daily(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        java.util.UUID userId = CurrentUser.id();
        return cache.get(userId, "dashboard-daily:" + from + ":" + to, TTL, () -> service.daily(userId, from, to));
    }
}
