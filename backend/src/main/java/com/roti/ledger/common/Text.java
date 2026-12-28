package com.roti.ledger.common;

public final class Text {

    private Text() {
    }

    /** Trims; empty text becomes null so the database stores "no notes" one way only. */
    public static String clean(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
