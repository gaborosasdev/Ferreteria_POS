package com.hardwarestore.pos.controller;

import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final JdbcTemplate jdbc;

    public HealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public Map<String, Object> health() {
        Map<String, Object> row = jdbc.queryForMap("""
            SELECT current_user AS db_user,
                   now()::text  AS server_time,
                   (SELECT count(*) FROM hardware_store.product) AS products
            """);
        return Map.of("status", "ok", "app", row);
    }
}