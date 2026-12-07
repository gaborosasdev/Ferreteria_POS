package com.hardwarestore.pos.inventory.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record StockMovementRow(Long id, OffsetDateTime createdAt, String type, BigDecimal quantity,
                               BigDecimal stockAfter, String reason, String userName) {
}
