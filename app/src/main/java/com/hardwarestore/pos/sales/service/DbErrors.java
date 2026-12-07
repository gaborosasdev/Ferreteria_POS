package com.hardwarestore.pos.sales.service;

/** Convierte el error de PostgreSQL (RAISE EXCEPTION) en un texto que se puede mostrar. */
public final class DbErrors {

    private DbErrors() {
    }

    public static String clean(Throwable ex) {
        Throwable root = ex;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        String m = root.getMessage() == null ? "No se pudo completar la operación." : root.getMessage();
        int nl = m.indexOf('\n');
        if (nl > 0) {
            m = m.substring(0, nl);
        }
        return m.replaceFirst("^ERROR:\\s*", "");
    }
}
