package com.hardwarestore.pos.sales.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Resumen de las ventas de hoy (hora de la Ciudad de México). */
public record DaySummary(long completed, BigDecimal total, long cancelled) {

    public BigDecimal getAverage() {
        return completed == 0 ? BigDecimal.ZERO : total.divide(BigDecimal.valueOf(completed), 2, RoundingMode.HALF_UP);
    }
}
