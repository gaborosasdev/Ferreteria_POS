package com.hardwarestore.pos.inventory.dto;

import java.util.List;

import com.hardwarestore.pos.inventory.entity.Product;

/** Conteo de productos por nivel de existencia. */
public record StockCounts(long all, long ok, long low, long out) {

    public static final String OK = "ok";
    public static final String LOW = "low";
    public static final String OUT = "out";

    /** out: sin existencia; low: en o por debajo del mínimo; ok: por encima del mínimo. */
    public static String stateOf(Product p) {
        if (p.getStock().signum() <= 0) {
            return OUT;
        }
        return p.getStock().compareTo(p.getMinStock()) <= 0 ? LOW : OK;
    }

    public static StockCounts of(List<Product> list) {
        long ok = list.stream().filter(p -> OK.equals(stateOf(p))).count();
        long low = list.stream().filter(p -> LOW.equals(stateOf(p))).count();
        long out = list.stream().filter(p -> OUT.equals(stateOf(p))).count();
        return new StockCounts(list.size(), ok, low, out);
    }

    /** view: all | ok | low | out (cualquier otro valor = all). */
    public static List<Product> filter(List<Product> list, String view) {
        if (!OK.equals(view) && !LOW.equals(view) && !OUT.equals(view)) {
            return list;
        }
        return list.stream().filter(p -> view.equals(stateOf(p))).toList();
    }
}
