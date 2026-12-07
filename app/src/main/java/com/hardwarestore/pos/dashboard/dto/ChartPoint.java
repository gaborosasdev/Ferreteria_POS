package com.hardwarestore.pos.dashboard.dto;

import java.math.BigDecimal;

/** Un día de la gráfica semanal; x e y ya vienen en coordenadas del SVG. */
public record ChartPoint(String label, BigDecimal total, String x, String y, boolean last) {
}
