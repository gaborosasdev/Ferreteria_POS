package com.hardwarestore.pos.dashboard.dto;

import java.math.BigDecimal;
import java.util.List;

import com.hardwarestore.pos.reports.dto.LowStockRow;

/** Todo lo que pinta el dashboard. Los "delta" son null cuando no hay periodo anterior con qué comparar. */
public record DashboardView(
        BigDecimal todayTotal, long todaySales, BigDecimal todayDelta,
        long activeProducts, long customers, long newCustomersMonth,
        long lowStockCount, List<LowStockRow> lowStock,
        BigDecimal weekTotal, BigDecimal weekDelta, String weekRange,
        List<ChartPoint> points, List<AxisTick> ticks, String linePath, String areaPath) {
}
