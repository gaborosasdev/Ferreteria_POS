package com.hardwarestore.pos.inventory.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hardwarestore.pos.inventory.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    @Query(value = "SELECT count(*) FROM hardware_store.product WHERE category_id = :id", nativeQuery = true)
    long countProducts(@Param("id") Long id);

    /** Pares [category_id, cantidad de productos]. */
    @Query(value = "SELECT category_id, count(*) FROM hardware_store.product GROUP BY category_id", nativeQuery = true)
    List<Object[]> countProductsByCategory();
}
