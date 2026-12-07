package com.tickethub.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.List;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TicketReportBuilderTest {

    private static final Instant NOW = Instant.parse("2026-12-05T18:00:00Z");

    private static ReportRow row(long id, String title, int status, String statusName, String priority, Instant limit, Instant resolved) {
        return new ReportRow(id, title, "Hardware", priority, status, statusName, "Ana Pérez", "Luis Gómez", null,
                Instant.parse("2026-12-04T15:00:00Z"), Instant.parse("2026-12-04T23:00:00Z"), limit, null, resolved, 2);
    }

    private XSSFWorkbook open(byte[] data) throws Exception {
        return new XSSFWorkbook(new ByteArrayInputStream(data));
    }

    @Test
    @DisplayName("el archivo tiene las hojas Resumen y Folios, con los encabezados y una fila por folio")
    void hasSheetsHeadersAndRows() throws Exception {
        List<ReportRow> rows = List.of(
                row(1, "No abre el correo", 104, "En proceso", "MEDIA", Instant.parse("2026-12-08T00:00:00Z"), null),
                row(2, "Impresora", 107, "Cerrado", "ALTA", Instant.parse("2026-12-05T00:00:00Z"), Instant.parse("2026-12-04T20:00:00Z")));

        try (XSSFWorkbook book = open(new TicketReportBuilder().build(rows, NOW))) {
            assertThat(book.getSheetName(0)).isEqualTo("Resumen");
            assertThat(book.getSheetName(1)).isEqualTo("Folios");
            Sheet folios = book.getSheet("Folios");
            assertThat(folios.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Folio");
            assertThat(folios.getRow(0).getCell(14).getStringCellValue()).isEqualTo("SLA de resolución");
            assertThat(folios.getLastRowNum()).isEqualTo(2); // encabezado + 2 folios
            assertThat(folios.getRow(1).getCell(0).getStringCellValue()).isEqualTo("TH-0001");
            assertThat(folios.getRow(1).getCell(1).getStringCellValue()).isEqualTo("No abre el correo");
            assertThat(folios.getRow(1).getCell(3).getStringCellValue()).isEqualTo("Media");
            assertThat(folios.getRow(2).getCell(13).getNumericCellValue()).isEqualTo(2.0); // adjuntos
        }
    }

    @Test
    @DisplayName("las fechas salen en hora del centro de México y el agente vacío queda en blanco")
    void formatsDates() throws Exception {
        try (XSSFWorkbook book = open(new TicketReportBuilder().build(
                List.of(row(1, "x", 104, "En proceso", "MEDIA", null, null)), NOW))) {
            Sheet folios = book.getSheet("Folios");
            // 2026-12-04 15:00 UTC = 09:00 en la Ciudad de México (UTC-6)
            assertThat(folios.getRow(1).getCell(8).getStringCellValue()).isEqualTo("04/12/2026 09:00");
            assertThat(folios.getRow(1).getCell(7).getStringCellValue()).isEmpty();
            assertThat(folios.getRow(1).getCell(10).getStringCellValue()).isEmpty();
        }
    }

    @Test
    @DisplayName("un asunto que empieza con = se guarda como texto, nunca como fórmula (cliente tóxico)")
    void formulaLikeTitleStaysText() throws Exception {
        String hostile = "=HYPERLINK(\"http://malo.example\",\"clic\")";
        try (XSSFWorkbook book = open(new TicketReportBuilder().build(
                List.of(row(1, hostile, 104, "En proceso", "MEDIA", null, null)), NOW))) {
            var cell = book.getSheet("Folios").getRow(1).getCell(1);
            assertThat(cell.getCellType()).isEqualTo(CellType.STRING);
            assertThat(cell.getStringCellValue()).isEqualTo(hostile);
        }
    }

    @Test
    @DisplayName("el SLA se clasifica: cumplido, fuera de tiempo, en tiempo, vencido y cancelado")
    void classifiesSla() {
        Instant limit = Instant.parse("2026-12-06T00:00:00Z");
        assertThat(TicketReportBuilder.sla(row(1, "a", 107, "Cerrado", "MEDIA", limit, Instant.parse("2026-12-05T00:00:00Z")), NOW)).isEqualTo("Cumplido");
        assertThat(TicketReportBuilder.sla(row(1, "a", 107, "Cerrado", "MEDIA", limit, Instant.parse("2026-12-07T00:00:00Z")), NOW)).isEqualTo("Fuera de tiempo");
        assertThat(TicketReportBuilder.sla(row(1, "a", 104, "En proceso", "MEDIA", limit, null), NOW)).isEqualTo("En tiempo");
        assertThat(TicketReportBuilder.sla(row(1, "a", 104, "En proceso", "MEDIA", Instant.parse("2026-12-04T00:00:00Z"), null), NOW)).isEqualTo("Vencido");
        assertThat(TicketReportBuilder.sla(row(1, "a", 108, "Cancelado", "MEDIA", limit, null), NOW)).isEqualTo("—");
    }

    @Test
    @DisplayName("el resumen cuenta por estatus, prioridad y cumplimiento")
    void summaryCounts() throws Exception {
        List<ReportRow> rows = List.of(
                row(1, "a", 104, "En proceso", "MEDIA", Instant.parse("2026-12-09T00:00:00Z"), null),
                row(2, "b", 104, "En proceso", "ALTA", Instant.parse("2026-12-09T00:00:00Z"), null),
                row(3, "c", 107, "Cerrado", "ALTA", Instant.parse("2026-12-05T00:00:00Z"), Instant.parse("2026-12-04T20:00:00Z")));
        try (XSSFWorkbook book = open(new TicketReportBuilder().build(rows, NOW))) {
            Sheet summary = book.getSheet("Resumen");
            StringBuilder all = new StringBuilder();
            summary.forEach(r -> { all.append('|'); r.forEach(c -> all.append(c.getCellType() == CellType.NUMERIC
                    ? String.valueOf((long) c.getNumericCellValue()) : c.getStringCellValue()).append('~')); });
            String text = all.toString();
            assertThat(text).contains("Total de folios~3~").contains("En proceso~2~").contains("Cerrado~1~")
                    .contains("Alta~2~").contains("Media~1~").contains("Resueltos a tiempo~100 %~");
        }
    }

    @Test
    @DisplayName("sin folios el archivo se genera igual, con el resumen en cero")
    void emptyReport() throws Exception {
        try (XSSFWorkbook book = open(new TicketReportBuilder().build(List.of(), NOW))) {
            assertThat(book.getSheet("Folios").getLastRowNum()).isEqualTo(0);
            assertThat(book.getSheet("Resumen").getRow(3).getCell(1).getNumericCellValue()).isEqualTo(0.0);
        }
    }
}
