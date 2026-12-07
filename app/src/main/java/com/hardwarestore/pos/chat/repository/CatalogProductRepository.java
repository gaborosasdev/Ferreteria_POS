package com.hardwarestore.pos.chat.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hardwarestore.pos.chat.entity.CatalogProduct;

public interface CatalogProductRepository extends JpaRepository<CatalogProduct, Long> {

    List<CatalogProduct> findTop5ByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(String name, String description);
}
