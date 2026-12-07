package com.hardwarestore.pos.inventory.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.inventory.dto.SupplierForm;
import com.hardwarestore.pos.inventory.entity.Supplier;
import com.hardwarestore.pos.inventory.repository.SupplierRepository;

@Service
public class SupplierService {

    private final SupplierRepository suppliers;

    public SupplierService(SupplierRepository suppliers) {
        this.suppliers = suppliers;
    }

    @Transactional(readOnly = true)
    public List<Supplier> list() {
        return suppliers.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public Supplier get(Long id) {
        return suppliers.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("El proveedor no existe."));
    }

    @Transactional
    public Supplier create(SupplierForm form) {
        if (suppliers.existsByNameIgnoreCase(form.getName().trim())) {
            throw new IllegalArgumentException("Ya existe un proveedor con ese nombre.");
        }
        Supplier s = new Supplier();
        apply(s, form);
        return suppliers.save(s);
    }

    @Transactional
    public Supplier update(Long id, SupplierForm form) {
        Supplier s = get(id);
        if (suppliers.existsByNameIgnoreCaseAndIdNot(form.getName().trim(), id)) {
            throw new IllegalArgumentException("Ya existe un proveedor con ese nombre.");
        }
        apply(s, form);
        return suppliers.save(s);
    }

    @Transactional
    public void toggleActive(Long id) {
        Supplier s = get(id);
        s.setActive(!s.isActive());
        suppliers.save(s);
    }

    private void apply(Supplier s, SupplierForm form) {
        s.setName(form.getName().trim());
        s.setPhone(blankToNull(form.getPhone()));
        s.setEmail(blankToNull(form.getEmail()));
    }

    private String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }
}
