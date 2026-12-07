package com.tickethub.service;

import com.tickethub.dto.response.AttachmentResponse;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Component;

/**
 * Guarda y lee los adjuntos con JDBC directo. Así la lista de un folio nunca carga el contenido de los archivos
 * (solo sus datos) y el contenido se lee únicamente al descargar uno.
 */
@Component
@RequiredArgsConstructor
public class AttachmentStore {

    /** Un archivo ya guardado, con su contenido, listo para descargar. */
    public record Stored(Long id, String nombre, String tipo, byte[] contenido) {
    }

    private final JdbcTemplate jdbc;

    public long save(long folioId, long userId, String name, String type, byte[] content) {
        GeneratedKeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO adjuntos (idFolio, idUsuario, nombreOriginal, tipo, tamano, contenido, creadoEn)"
                            + " VALUES (?, ?, ?, ?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS);
            ps.setLong(1, folioId);
            ps.setLong(2, userId);
            ps.setString(3, name);
            ps.setString(4, type);
            ps.setInt(5, content.length);
            ps.setBytes(6, content);
            ps.setObject(7, LocalDateTime.now(ZoneOffset.UTC));
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    public int count(long folioId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM adjuntos WHERE idFolio = ?", Integer.class, folioId);
        return count == null ? 0 : count;
    }

    /**
     * Los adjuntos de un folio, del más viejo al más nuevo. Quien solo es solicitante ve "Soporte" en lugar del
     * nombre del personal que subió un archivo (igual que en el historial).
     */
    public List<AttachmentResponse> list(long folioId, boolean viewerIsStaff, long viewerId) {
        return jdbc.query("""
                SELECT a.idAdjunto, a.nombreOriginal, a.tipo, a.tamano, a.creadoEn, a.idUsuario, u.rol,
                       CONCAT(u.nombres, ' ', u.apellidoPaterno) AS nombre
                FROM adjuntos a JOIN usuarios u ON u.idUsuario = a.idUsuario
                WHERE a.idFolio = ? ORDER BY a.idAdjunto
                """, (rs, i) -> {
            boolean uploaderIsStaff = !"SOLICITANTE".equals(rs.getString("rol"));
            boolean hideName = !viewerIsStaff && uploaderIsStaff && rs.getLong("idUsuario") != viewerId;
            return new AttachmentResponse(rs.getLong("idAdjunto"), rs.getString("nombreOriginal"), rs.getString("tipo"),
                    rs.getInt("tamano"), hideName ? "Soporte" : rs.getString("nombre"),
                    rs.getObject("creadoEn", LocalDateTime.class).toInstant(ZoneOffset.UTC));
        }, folioId);
    }

    /** El archivo con su contenido, solo si pertenece a ese folio (un id de otro folio responde vacío). */
    public Optional<Stored> find(long folioId, long attachmentId) {
        return jdbc.query("SELECT idAdjunto, nombreOriginal, tipo, contenido FROM adjuntos WHERE idAdjunto = ? AND idFolio = ?",
                (rs, i) -> new Stored(rs.getLong("idAdjunto"), rs.getString("nombreOriginal"), rs.getString("tipo"),
                        rs.getBytes("contenido")), attachmentId, folioId).stream().findFirst();
    }
}
