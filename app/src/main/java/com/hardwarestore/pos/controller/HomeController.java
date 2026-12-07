package com.hardwarestore.pos.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.hardwarestore.pos.dashboard.DashboardService;
import com.hardwarestore.pos.reports.service.ReportService;
import com.hardwarestore.pos.sales.service.SaleService;

@Controller
public class HomeController {

    private static final Locale ES = Locale.forLanguageTag("es-MX");

    private final DashboardService dashboard;
    private final ReportService reports;
    private final SaleService sales;

    public HomeController(DashboardService dashboard, ReportService reports, SaleService sales) {
        this.dashboard = dashboard;
        this.reports = reports;
        this.sales = sales;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/")
    public String home(Authentication authentication, Model model) {
        boolean staff = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_SELLER".equals(a.getAuthority()));
        if (!staff) {
            return "redirect:/chat";   // los clientes solo usan el chat
        }
        model.addAttribute("d", dashboard.build());
        model.addAttribute("latestSales", sales.recent(5));
        model.addAttribute("topProducts", reports.topProducts(5));
        model.addAttribute("payments", SaleService.PAYMENT_LABELS);
        model.addAttribute("todayLabel", LocalDate.now(ZoneId.of("America/Mexico_City"))
                .format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES)));
        return "home";
    }
}
