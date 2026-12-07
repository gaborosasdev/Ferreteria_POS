package com.hardwarestore.pos.inventory.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/** Renglón del historial general de movimientos. */
public record StockLogRow(OffsetDateTime createdAt, String type, String productName, String unit,
                          BigDecimal quantity, String reason, String userName) {
}
