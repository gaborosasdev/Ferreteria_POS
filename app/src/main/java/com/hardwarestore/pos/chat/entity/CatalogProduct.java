package com.hardwarestore.pos.chat.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Vista v_product_catalog: lo único que el chatbot puede consultar. */
@Entity
@Immutable
@Table(name = "v_product_catalog")
public class CatalogProduct {

    @Id
    private Long id;
    private String sku;
    private String name;
    private String description;
    private BigDecimal price;
    private BigDecimal stock;
    private String unit;
    private String category;
    private boolean available;

    public Long getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public BigDecimal getStock() { return stock; }
    public String getUnit() { return unit; }
    public String getCategory() { return category; }
    public boolean isAvailable() { return available; }
}
