package com.hardwarestore.pos.sales.dto;

import java.math.BigDecimal;

/** Cliente con sus compras completadas (para la lista y el panel de historial). */
public record CustomerRow(Long id, String name, String phone, String email, long purchases, BigDecimal total) {
}
