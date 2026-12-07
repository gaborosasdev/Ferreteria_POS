package com.hardwarestore.pos.chat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Vista mínima de la tabla customer, solo lo que necesita el chat. */
@Entity
@Table(name = "customer")
public class Customer {

    @Id
    private Long id;

    private String name;

    @Column(name = "user_id")
    private Long userId;

    public Long getId() { return id; }
    public String getName() { return name; }
    public Long getUserId() { return userId; }
}
