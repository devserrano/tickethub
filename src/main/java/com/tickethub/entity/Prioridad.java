package com.tickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Catálogo de prioridades con sus horas de SLA (tabla `prioridades`). El id se asigna a mano, no es autoincremental. */
@Entity
@Table(name = "prioridades")
@Getter
@Setter
@NoArgsConstructor
public class Prioridad {

    @Id
    @Column(name = "idPrioridad")
    private Short id;

    @Column(nullable = false, length = 10)
    private String clave; // CRITICA, ALTA, MEDIA o BAJA

    @Column(nullable = false, length = 30)
    private String nombre;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(nullable = false)
    private Integer horasRespuesta;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    @Column(nullable = false)
    private Integer horasResolucion;
}
