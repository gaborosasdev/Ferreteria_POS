package com.hardwarestore.pos.sales.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.chat.entity.Customer;
import com.hardwarestore.pos.chat.repository.CustomerRepository;
import com.hardwarestore.pos.sales.dto.CustomerForm;

@Service
public class CustomerService {

    private final CustomerRepository customers;

    public CustomerService(CustomerRepository customers) {
        this.customers = customers;
    }

    @Transactional(readOnly = true)
    public List<Customer> list() {
        return customers.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public Customer get(Long id) {
        return customers.findById(id).orElseThrow(() -> new IllegalArgumentException("El cliente no existe."));
    }

    @Transactional
    public Customer create(CustomerForm form) {
        Customer c = new Customer();
        apply(c, form);
        return customers.save(c);
    }

    @Transactional
    public Customer update(Long id, CustomerForm form) {
        Customer c = get(id);
        apply(c, form);
        return customers.save(c);
    }

    private void apply(Customer c, CustomerForm form) {
        c.setName(form.getName().trim());
        c.setPhone(blankToNull(form.getPhone()));
        c.setEmail(blankToNull(form.getEmail()));
    }

    private String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }
}
