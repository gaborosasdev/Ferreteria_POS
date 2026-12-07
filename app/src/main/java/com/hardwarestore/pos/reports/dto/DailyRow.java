package com.hardwarestore.pos.reports.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** pct: porcentaje del día con más ventas, para dibujar la barra. */
public record DailyRow(LocalDate day, long sales, BigDecimal total, int pct) {
}
