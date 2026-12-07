package com.hardwarestore.pos.inventory.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.hardwarestore.pos.inventory.entity.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @Query("select p from Product p join fetch p.category left join fetch p.supplier order by p.name")
    List<Product> findAllWithRelations();

    @Query("select p from Product p join fetch p.category left join fetch p.supplier "
         + "where lower(p.name) like lower(concat('%', :q, '%')) or lower(p.sku) like lower(concat('%', :q, '%')) "
         + "order by p.name")
    List<Product> search(@Param("q") String q);

    @Query("select p from Product p join fetch p.category left join fetch p.supplier where p.id = :id")
    Optional<Product> findWithRelationsById(@Param("id") Long id);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);
}
