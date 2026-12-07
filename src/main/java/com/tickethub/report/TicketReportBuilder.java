package com.tickethub.report;

import com.tickethub.util.Folios;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/**
 * Arma el archivo de Excel del reporte de folios. No toca la base: recibe las filas ya consultadas, así se puede
 * probar sola. Todo lo que escribe una persona (título, nombres) se guarda como TEXTO: aunque alguien ponga
 * "=HYPERLINK(...)" de asunto, Excel lo muestra tal cual y no lo ejecuta.
 */
public class TicketReportBuilder {

    private static final ZoneId MEXICO = ZoneId.of("America/Mexico_City");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String[] COLUMNS = {"Folio", "Asunto", "Categoría", "Prioridad", "Estatus", "Creado por", "Revisor",
            "Agente", "Creado", "Límite de respuesta", "Límite de resolución", "Primera respuesta", "Resuelto", "Adjuntos",
            "SLA de resolución"};
    private static final int[] WIDTHS = {11, 42, 16, 12, 24, 24, 24, 24, 17, 19, 19, 17, 17, 10, 18};
    private static final Map<String, String> PRIORITY = Map.of("CRITICA", "Crítica", "ALTA", "Alta", "MEDIA", "Media", "BAJA", "Baja");

    public byte[] build(List<ReportRow> rows, Instant generatedAt) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Styles styles = new Styles(workbook);
            summarySheet(workbook, styles, rows, generatedAt);
            ticketsSheet(workbook, styles, rows, generatedAt);
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---------- Hoja "Folios" ----------
    private void ticketsSheet(XSSFWorkbook workbook, Styles styles, List<ReportRow> rows, Instant now) {
        Sheet sheet = workbook.createSheet("Folios");
        Row header = sheet.createRow(0);
        for (int i = 0; i < COLUMNS.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(COLUMNS[i]);
            cell.setCellStyle(styles.header);
            sheet.setColumnWidth(i, WIDTHS[i] * 256);
        }
        int index = 1;
        for (ReportRow r : rows) {
            Row row = sheet.createRow(index++);
            text(row, 0, Folios.formato(r.idFolio()), styles.body);
            text(row, 1, r.titulo(), styles.wrap);
            text(row, 2, r.categoria(), styles.body);
            text(row, 3, PRIORITY.getOrDefault(r.prioridad(), "—"), styles.body);
            text(row, 4, r.estatus(), styles.body);
            text(row, 5, r.creador(), styles.body);
            text(row, 6, r.revisor(), styles.body);
            text(row, 7, r.agente(), styles.body);
            date(row, 8, r.creadoEn(), styles.body);
            date(row, 9, r.limiteRespuestaEn(), styles.body);
            date(row, 10, r.limiteResolucionEn(), styles.body);
            date(row, 11, r.primeraRespuestaEn(), styles.body);
            date(row, 12, r.resueltoEn(), styles.body);
            Cell attachments = row.createCell(13);
            attachments.setCellValue(r.adjuntos());
            attachments.setCellStyle(styles.center);
            text(row, 14, sla(r, now), styles.body);
        }
        sheet.createFreezePane(0, 1);
        sheet.setAutoFilter(new CellRangeAddress(0, Math.max(rows.size(), 1), 0, COLUMNS.length - 1));
    }

    /**
     * Cumplimiento del SLA de resolución de un folio. Si ya se resolvió: ¿llegó a tiempo? Si sigue abierto: ¿ya
     * pasó el límite? Los cancelados no cuentan.
     */
    static String sla(ReportRow r, Instant now) {
        if (r.idEstatus() == 108 || r.limiteResolucionEn() == null) {
            return "—";
        }
        if (r.resueltoEn() != null) {
            return r.resueltoEn().isAfter(r.limiteResolucionEn()) ? "Fuera de tiempo" : "Cumplido";
        }
        return now.isAfter(r.limiteResolucionEn()) ? "Vencido" : "En tiempo";
    }

    // ---------- Hoja "Resumen" ----------
    private void summarySheet(XSSFWorkbook workbook, Styles styles, List<ReportRow> rows, Instant generatedAt) {
        Sheet sheet = workbook.createSheet("Resumen");
        sheet.setColumnWidth(0, 34 * 256);
        sheet.setColumnWidth(1, 14 * 256);
        int line = 0;
        text(sheet.createRow(line++), 0, "TicketHub · Reporte de folios", styles.title);
        text(sheet.createRow(line++), 0, "Generado el " + STAMP.format(generatedAt.atZone(MEXICO)) + " (hora del centro de México)", styles.note);
        line++;
        Row total = sheet.createRow(line++);
        text(total, 0, "Total de folios", styles.totalLabel);
        number(total, 1, rows.size(), styles.totalValue);
        line++;

        line = block(sheet, styles, line, "Por estatus", count(rows, ReportRow::estatus, r -> r.idEstatus()));
        line = block(sheet, styles, line, "Por prioridad", count(rows, r -> PRIORITY.getOrDefault(r.prioridad(), "Sin prioridad"), r -> priorityOrder(r.prioridad())));
        line = block(sheet, styles, line, "Por categoría", count(rows, ReportRow::categoria, r -> 0));

        Map<String, Long> sla = new LinkedHashMap<>();
        for (String key : new String[]{"Cumplido", "En tiempo", "Fuera de tiempo", "Vencido"}) {
            sla.put(key, rows.stream().filter(r -> sla(r, generatedAt).equals(key)).count());
        }
        line = block(sheet, styles, line, "Cumplimiento del SLA de resolución", sla);
        long resolved = sla.get("Cumplido") + sla.get("Fuera de tiempo");
        Row percentage = sheet.createRow(line);
        text(percentage, 0, "Resueltos a tiempo", styles.totalLabel);
        Cell value = percentage.createCell(1);
        value.setCellValue(resolved == 0 ? "—" : Math.round(sla.get("Cumplido") * 100.0 / resolved) + " %");
        value.setCellStyle(styles.totalValue);
    }

    /** Un bloque "título + filas etiqueta/cantidad". Devuelve la siguiente línea libre (deja una de separación). */
    private int block(Sheet sheet, Styles styles, int line, String title, Map<String, Long> data) {
        Row head = sheet.createRow(line++);
        text(head, 0, title, styles.header);
        text(head, 1, "Folios", styles.header);
        if (data.isEmpty()) {
            text(sheet.createRow(line++), 0, "Sin datos", styles.note);
        }
        for (Map.Entry<String, Long> entry : data.entrySet()) {
            Row row = sheet.createRow(line++);
            text(row, 0, entry.getKey(), styles.body);
            number(row, 1, entry.getValue(), styles.center);
        }
        return line + 1;
    }

    /** Cuenta folios por una etiqueta, en el orden del criterio dado (p. ej. el flujo de estatus, no el alfabético). */
    private Map<String, Long> count(List<ReportRow> rows, Function<ReportRow, String> label, Function<ReportRow, Integer> order) {
        Map<String, Integer> position = new LinkedHashMap<>();
        rows.forEach(r -> position.putIfAbsent(label.apply(r), order.apply(r)));
        return rows.stream().collect(Collectors.groupingBy(label, Collectors.counting())).entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByKey((a, b) -> {
                    int byOrder = Integer.compare(position.get(a), position.get(b));
                    return byOrder != 0 ? byOrder : a.compareToIgnoreCase(b);
                }))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    private static int priorityOrder(String key) {
        return switch (key == null ? "" : key) {
            case "CRITICA" -> 1;
            case "ALTA" -> 2;
            case "MEDIA" -> 3;
            case "BAJA" -> 4;
            default -> 5;
        };
    }

    // ---------- Celdas ----------
    private static void text(Row row, int column, String value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value == null ? "" : value); // siempre como texto, nunca como fórmula
        cell.setCellStyle(style);
    }

    private static void number(Row row, int column, double value, CellStyle style) {
        Cell cell = row.createCell(column);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private static void date(Row row, int column, Instant value, CellStyle style) {
        text(row, column, value == null ? "" : STAMP.format(value.atZone(MEXICO)), style);
    }

    /** Los estilos se crean una sola vez por libro (Excel tiene un límite de estilos distintos). */
    private static final class Styles {
        final CellStyle header;
        final CellStyle body;
        final CellStyle wrap;
        final CellStyle center;
        final CellStyle title;
        final CellStyle note;
        final CellStyle totalLabel;
        final CellStyle totalValue;

        Styles(XSSFWorkbook workbook) {
            Font bold = workbook.createFont();
            bold.setBold(true);
            Font white = workbook.createFont();
            white.setBold(true);
            white.setColor(IndexedColors.WHITE.getIndex());
            Font big = workbook.createFont();
            big.setBold(true);
            big.setFontHeightInPoints((short) 16);
            Font grey = workbook.createFont();
            grey.setItalic(true);
            grey.setColor(IndexedColors.GREY_50_PERCENT.getIndex());

            header = style(workbook, white, true, false);
            header.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            body = style(workbook, null, true, false);
            wrap = style(workbook, null, true, true);
            center = style(workbook, null, true, false);
            center.setAlignment(HorizontalAlignment.CENTER);
            title = style(workbook, big, false, false);
            note = style(workbook, grey, false, false);
            totalLabel = style(workbook, bold, true, false);
            totalValue = style(workbook, bold, true, false);
            totalValue.setAlignment(HorizontalAlignment.CENTER);
        }

        private static CellStyle style(XSSFWorkbook workbook, Font font, boolean border, boolean wrapText) {
            CellStyle style = workbook.createCellStyle();
            if (font != null) {
                style.setFont(font);
            }
            if (border) {
                style.setBorderBottom(BorderStyle.THIN);
                style.setBorderTop(BorderStyle.THIN);
                style.setBorderLeft(BorderStyle.THIN);
                style.setBorderRight(BorderStyle.THIN);
            }
            style.setWrapText(wrapText);
            return style;
        }
    }
}
