package com.tickethub.util;

/** El folio visible (TH-0012) se arma con el número y no se guarda aparte (TIC-02, FLU-07). */
public final class Folios {

    private Folios() {
    }

    public static String formato(long idFolio) {
        return String.format("TH-%04d", idFolio);
    }
}
