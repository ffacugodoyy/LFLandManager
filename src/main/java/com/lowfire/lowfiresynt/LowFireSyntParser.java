package com.lowfire.lowfiresynt;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.ArrayList;
import java.util.List;

public final class LowFireSyntParser {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private LowFireSyntParser() {}

    /**
     * Agrupa argumentos respetando comillas dobles ("...") y comillas escapadas (\").
     */
    public static List<String> tokenize(String[] rawArgs) {
        String joined = String.join(" ", rawArgs);
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        boolean escaping = false;

        for (int i = 0; i < joined.length(); i++) {
            char c = joined.charAt(i);
            if (escaping) {
                current.append(c);
                escaping = false;
                continue;
            }
            if (c == '\\') {
                escaping = true;
                continue;
            }
            if (c == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (Character.isWhitespace(c) && !inQuotes) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(c);
            }
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    public static Component colorize(String legacyText) {
        if (legacyText == null) return Component.empty();
        return LEGACY.deserialize(legacyText);
    }

    public static String sanitizePlayer(String name) {
        if (name == null) return "";
        return name.replaceAll("[^a-zA-Z0-9_]", "");
    }
}
