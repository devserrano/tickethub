package com.tickethub.service;

import java.util.Optional;

/**
 * Las reglas sobre qué archivo se acepta. Se decide por el CONTENIDO real del archivo (sus primeros bytes), no por
 * la extensión ni por el tipo que declara quien lo sube: un programa .exe renombrado a .pdf se rechaza.
 */
public final class AttachmentRules {

    public static final int MAX_BYTES = 5 * 1024 * 1024;
    public static final int MAX_PER_TICKET = 5;
    public static final String JPEG = "image/jpeg";
    public static final String PNG = "image/png";
    public static final String PDF = "application/pdf";

    private static final int MAX_NAME_LENGTH = 150;

    private AttachmentRules() {
    }

    /** El tipo real del archivo según su contenido, o vacío si no es JPG, PNG ni PDF. */
    public static Optional<String> detectType(byte[] data) {
        if (data == null || data.length < 5) {
            return Optional.empty();
        }
        if ((data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return Optional.of(JPEG);
        }
        if (data.length >= 8 && (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G'
                && data[4] == 0x0D && data[5] == 0x0A && data[6] == 0x1A && data[7] == 0x0A) {
            return Optional.of(PNG);
        }
        if (data[0] == '%' && data[1] == 'P' && data[2] == 'D' && data[3] == 'F' && data[4] == '-') {
            return Optional.of(PDF);
        }
        return Optional.empty();
    }

    /**
     * Un nombre seguro para guardar y mostrar: sin carpetas (../../etc), sin caracteres de control ni de
     * dirección de texto, y de largo acotado. Si no queda nada, "archivo".
     */
    public static String safeName(String original) {
        String name = original == null ? "" : original;
        name = name.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        name = name.replaceAll("[\\p{Cntrl}\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]", "").trim();
        if (name.length() > MAX_NAME_LENGTH) {
            String extension = name.contains(".") ? name.substring(name.lastIndexOf('.')) : "";
            extension = extension.length() > 10 ? "" : extension;
            name = name.substring(0, MAX_NAME_LENGTH - extension.length()) + extension;
        }
        return name.isBlank() || name.equals(".") || name.equals("..") ? "archivo" : name;
    }
}
