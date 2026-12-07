package com.hardwarestore.pos.reports.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import com.hardwarestore.pos.reports.dto.DailyRow;
import com.hardwarestore.pos.reports.service.ReportService;

@Controller
public class ReportController {

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    /** Solo ADMIN (la ruta empieza con /admin). */
    @GetMapping("/admin/reports")
    public String index(Model model) {
        var daily = reports.dailySales(30);
        LocalDate today = LocalDate.now(ZoneId.of("America/Mexico_City"));
        DailyRow todayRow = daily.stream().filter(d -> d.day().equals(today)).findFirst().orElse(null);

        model.addAttribute("todaySales", todayRow == null ? 0L : todayRow.sales());
        model.addAttribute("todayTotal", todayRow == null ? BigDecimal.ZERO : todayRow.total());
        model.addAttribute("daily", daily);
        model.addAttribute("top", reports.topProducts(10));
        model.addAttribute("low", reports.lowStock());
        return "reports/index";
    }
}
