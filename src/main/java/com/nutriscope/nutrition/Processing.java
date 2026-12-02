package com.nutriscope.nutrition;

import java.util.Locale;

/** How processed a food is, loosely following the NOVA classification. */
public enum Processing {
    WHOLE, MINIMAL, PROCESSED, ULTRA_PROCESSED;

    /** Lenient parse for values coming from the AI or CSV; unknown values map to PROCESSED. */
    public static Processing parse(String value) {
        if (value == null || value.isBlank()) {
            return PROCESSED;
        }
        String v = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        for (Processing p : values()) {
            if (p.name().equals(v)) {
                return p;
            }
        }
        if (v.startsWith("ULTRA")) return ULTRA_PROCESSED;
        if (v.startsWith("MINIMAL")) return MINIMAL;
        if (v.startsWith("WHOLE") || v.equals("UNPROCESSED")) return WHOLE;
        return PROCESSED;
    }
}
