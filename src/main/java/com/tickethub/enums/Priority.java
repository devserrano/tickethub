package com.tickethub.enums;

public enum Priority {
    CRITICA(1, 1, 4),
    ALTA(2, 4, 24),
    MEDIA(3, 8, 72),
    BAJA(4, 24, 120);

    private final int id;
    private final int responseHours;
    private final int resolutionHours;

    Priority(int id, int responseHours, int resolutionHours) {
        this.id = id;
        this.responseHours = responseHours;
        this.resolutionHours = resolutionHours;
    }

    public int getId() {
        return id;
    }

    public int getResponseHours() {
        return responseHours;
    }

    public int getResolutionHours() {
        return resolutionHours;
    }
}
