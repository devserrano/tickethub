package com.tickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "docTicketDetalle")
@Getter
@Setter
@NoArgsConstructor
public class FolioDetalle {

    @Id
    @Column(name = "idFolio")
    private Long idFolio;

    @Column(nullable = false, length = 5000)
    private String descripcion;

    @Column(nullable = false)
    private Short idCategoria;

    private Short idPrioridad;

    @Column(length = 10)
    private String origenPrioridad;

    private Long idRevisor;

    private Long idAgente;

    @Column(length = 2000)
    private String solucion;

    @Column(length = 500)
    private String motivoRechazo;

    @Column(length = 500)
    private String motivoCancelacion;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private Short reaperturas = 0;

    private Instant limiteRespuestaEn;

    private Instant limiteResolucionEn;

    private Instant primeraRespuestaEn;

    private Instant resueltoEn;
}
