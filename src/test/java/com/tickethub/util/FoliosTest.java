package com.tickethub.util;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FoliosTest {

    @Test
    @DisplayName("el folio visible lleva TH- y el número con ceros (TIC-02)")
    void formatsFolioNumber() {
        assertThat(Folios.formato(1)).isEqualTo("TH-0001");
        assertThat(Folios.formato(12)).isEqualTo("TH-0012");
        assertThat(Folios.formato(12345)).isEqualTo("TH-12345");
    }
}
