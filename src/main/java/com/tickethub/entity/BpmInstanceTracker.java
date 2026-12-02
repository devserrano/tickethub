package com.tickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * El trackeo: una fila por cada paso del folio, y una sola activa. La columna calculada `activoUnico`
 * existe solo en la base (garantiza una fila activa por folio) y no se mapea.
 */
@Entity
@Table(name = "bpmInstanceTracker")
@Getter
@Setter
@NoArgsConstructor
public class BpmInstanceTracker {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idTracker")
    private Long id;

    @Column(nullable = false)
    private Long idBpmManager;

    @Column(nullable = false)
    private Short idFlujo;

    @Column(nullable = false)
    private Short idEstatus;

    private Long idUsuarioAsignado;

    @Column(nullable = false)
    private Long idUsuarioActor;

    @Column(nullable = false, length = 30)
    private String accionEntrada;

    @Column(nullable = false)
    private boolean activo;

    @Column(nullable = false)
    private Instant iniciaEn;

    private Instant terminaEn;
}
