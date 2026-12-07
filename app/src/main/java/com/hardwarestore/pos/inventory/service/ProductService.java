package com.hardwarestore.pos.inventory.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.inventory.dto.ProductForm;
import com.hardwarestore.pos.inventory.entity.Category;
import com.hardwarestore.pos.inventory.entity.Product;
import com.hardwarestore.pos.inventory.entity.Supplier;
import com.hardwarestore.pos.inventory.repository.CategoryRepository;
import com.hardwarestore.pos.inventory.repository.ProductRepository;
import com.hardwarestore.pos.inventory.repository.SupplierRepository;

@Service
public class ProductService {

    private final ProductRepository products;
    private final CategoryRepository categories;
    private final SupplierRepository suppliers;

    public ProductService(ProductRepository products, CategoryRepository categories, SupplierRepository suppliers) {
        this.products = products;
        this.categories = categories;
        this.suppliers = suppliers;
    }

    @Transactional(readOnly = true)
    public List<Product> list(String q) {
        return q == null || q.isBlank() ? products.findAllWithRelations() : products.search(q.trim());
    }

    @Transactional(readOnly = true)
    public Product get(Long id) {
        return products.findWithRelationsById(id)
                .orElseThrow(() -> new IllegalArgumentException("El producto no existe."));
    }

    @Transactional
    public Product create(ProductForm form) {
        if (products.existsBySkuIgnoreCase(form.getSku().trim())) {
            throw new IllegalArgumentException("Ya existe un producto con ese código.");
        }
        Product p = new Product();
        apply(p, form);
        return products.save(p);   // el stock nace en 0; se carga con una compra en Inventario
    }

    @Transactional
    public Product update(Long id, ProductForm form) {
        Product p = get(id);
        if (products.existsBySkuIgnoreCaseAndIdNot(form.getSku().trim(), id)) {
            throw new IllegalArgumentException("Ya existe un producto con ese código.");
        }
        apply(p, form);
        return products.save(p);
    }

    @Transactional
    public void toggleActive(Long id) {
        Product p = get(id);
        p.setActive(!p.isActive());
        products.save(p);
    }

    private void apply(Product p, ProductForm form) {
        p.setSku(form.getSku().trim());
        p.setName(form.getName().trim());
        p.setDescription(form.getDescription() == null || form.getDescription().isBlank()
                ? null : form.getDescription().trim());
        p.setPrice(form.getPrice());
        p.setCost(form.getCost());
        p.setMinStock(form.getMinStock());
        p.setUnit(form.getUnit());

        Category category = categories.findById(form.getCategoryId())
                .orElseThrow(() -> new IllegalArgumentException("La categoría no existe."));
        p.setCategory(category);

        Supplier supplier = null;
        if (form.getSupplierId() != null) {
            supplier = suppliers.findById(form.getSupplierId())
                    .orElseThrow(() -> new IllegalArgumentException("El proveedor no existe."));
        }
        p.setSupplier(supplier);
    }
}
