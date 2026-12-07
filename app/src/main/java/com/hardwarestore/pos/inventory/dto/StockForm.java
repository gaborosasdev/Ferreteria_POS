package com.hardwarestore.pos.inventory.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class StockForm {

    /** purchase = compra a proveedor; adjustment = ajuste manual (puede ser negativo). */
    @NotBlank(message = "Elige el tipo de movimiento")
    private String type = "purchase";

    @NotNull(message = "La cantidad es obligatoria")
    private BigDecimal quantity;

    @Size(max = 255, message = "Máximo 255 caracteres")
    private String reason;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
