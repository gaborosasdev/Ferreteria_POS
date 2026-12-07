package com.hardwarestore.pos.inventory.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ProductForm {

    @NotBlank(message = "El código (SKU) es obligatorio")
    @Size(max = 40, message = "Máximo 40 caracteres")
    private String sku;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 150, message = "Máximo 150 caracteres")
    private String name;

    private String description;

    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "0.00", message = "No puede ser negativo")
    @Digits(integer = 8, fraction = 2, message = "Máximo 2 decimales")
    private BigDecimal price;

    @DecimalMin(value = "0.00", message = "No puede ser negativo")
    @Digits(integer = 8, fraction = 2, message = "Máximo 2 decimales")
    private BigDecimal cost;

    @NotNull(message = "El stock mínimo es obligatorio")
    @DecimalMin(value = "0.000", message = "No puede ser negativo")
    @Digits(integer = 9, fraction = 3, message = "Máximo 3 decimales")
    private BigDecimal minStock = BigDecimal.ZERO;

    @NotBlank(message = "La unidad es obligatoria")
    @Size(max = 20)
    private String unit = "piece";

    @NotNull(message = "Elige una categoría")
    private Long categoryId;

    private Long supplierId;

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getCost() { return cost; }
    public void setCost(BigDecimal cost) { this.cost = cost; }
    public BigDecimal getMinStock() { return minStock; }
    public void setMinStock(BigDecimal minStock) { this.minStock = minStock; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
}
