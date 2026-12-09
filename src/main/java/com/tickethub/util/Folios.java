package com.tickethub.util;

public final class Folios {

    private Folios() {
    }

    public static String formato(long idFolio) {
        return String.format("TH-%04d", idFolio);
    }
}
