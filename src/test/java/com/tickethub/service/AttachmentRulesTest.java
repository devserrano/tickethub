package com.tickethub.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AttachmentRulesTest {

    private static byte[] bytes(int... values) {
        byte[] data = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            data[i] = (byte) values[i];
        }
        return data;
    }

    @Test
    @DisplayName("reconoce un JPG, un PNG y un PDF por su contenido")
    void detectsAllowedTypes() {
        assertThat(AttachmentRules.detectType(bytes(0xFF, 0xD8, 0xFF, 0xE0, 0x00, 0x10))).contains(AttachmentRules.JPEG);
        assertThat(AttachmentRules.detectType(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0))).contains(AttachmentRules.PNG);
        assertThat(AttachmentRules.detectType("%PDF-1.7 ...".getBytes(StandardCharsets.US_ASCII))).contains(AttachmentRules.PDF);
    }

    @Test
    @DisplayName("rechaza un ejecutable (MZ), un script y un HTML aunque se llamen .pdf")
    void rejectsDisguisedFiles() {
        assertThat(AttachmentRules.detectType(bytes('M', 'Z', 0x90, 0x00, 0x03, 0x00))).isEmpty();
        assertThat(AttachmentRules.detectType("<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(AttachmentRules.detectType("<html><body>hola</body></html>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(AttachmentRules.detectType("GIF89a......".getBytes(StandardCharsets.US_ASCII))).isEmpty();
    }

    @Test
    @DisplayName("rechaza un archivo vacío o demasiado corto")
    void rejectsEmptyAndTiny() {
        assertThat(AttachmentRules.detectType(new byte[0])).isEmpty();
        assertThat(AttachmentRules.detectType(null)).isEmpty();
        assertThat(AttachmentRules.detectType(bytes(0xFF, 0xD8))).isEmpty();
    }

    @Test
    @DisplayName("el nombre se limpia: sin carpetas, sin caracteres de control y con largo acotado")
    void sanitizesNames() {
        assertThat(AttachmentRules.safeName("../../etc/passwd")).isEqualTo("passwd");
        assertThat(AttachmentRules.safeName("C:\\Users\\ana\\foto.png")).isEqualTo("foto.png");
        assertThat(AttachmentRules.safeName("fo\u0000to\n.png")).isEqualTo("foto.png");
        assertThat(AttachmentRules.safeName("   ")).isEqualTo("archivo");
        assertThat(AttachmentRules.safeName(null)).isEqualTo("archivo");
        assertThat(AttachmentRules.safeName("..")).isEqualTo("archivo");
        assertThat(AttachmentRules.safeName("a".repeat(400) + ".pdf")).hasSize(150).endsWith(".pdf");
        assertThat(AttachmentRules.safeName("informe\u202Efdp.exe")).doesNotContain("\u202E");
    }
}
