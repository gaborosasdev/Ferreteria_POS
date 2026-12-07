package com.hardwarestore.pos.sales.service;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.chat.entity.Customer;
import com.hardwarestore.pos.chat.repository.CustomerRepository;
import com.hardwarestore.pos.sales.dto.CustomerForm;
import com.hardwarestore.pos.sales.dto.CustomerRow;

@Service
public class CustomerService {

    private final CustomerRepository customers;
    private final JdbcTemplate jdbc;

    public CustomerService(CustomerRepository customers, JdbcTemplate jdbc) {
        this.customers = customers;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<Customer> list() {
        return customers.findAllByOrderByNameAsc();
    }

    /** Clientes con número de compras completadas y monto acumulado. */
    @Transactional(readOnly = true)
    public List<CustomerRow> listWithStats() {
        return jdbc.query(
                "SELECT c.id, c.name, c.phone, c.email, "
              + "       count(s.id) FILTER (WHERE s.status = 'completed') AS purchases, "
              + "       COALESCE(sum(s.total) FILTER (WHERE s.status = 'completed'), 0) AS total "
              + "FROM hardware_store.customer c "
              + "LEFT JOIN hardware_store.sale s ON s.customer_id = c.id "
              + "GROUP BY c.id, c.name, c.phone, c.email ORDER BY c.name",
                (rs, n) -> new CustomerRow(rs.getLong("id"), rs.getString("name"), rs.getString("phone"),
                        rs.getString("email"), rs.getLong("purchases"), rs.getBigDecimal("total")));
    }

    @Transactional(readOnly = true)
    public long newThisMonth() {
        Long n = jdbc.queryForObject(
                "SELECT count(*) FROM hardware_store.customer "
              + "WHERE (created_at AT TIME ZONE 'America/Mexico_City') >= date_trunc('month', now() AT TIME ZONE 'America/Mexico_City')",
                Long.class);
        return n == null ? 0 : n;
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
