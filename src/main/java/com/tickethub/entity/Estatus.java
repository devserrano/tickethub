package com.tickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Catálogo de estatus (tabla `estatus`). El significado se consulta aquí; los folios no lo copian (FLU-05). */
@Entity
@Table(name = "estatus")
@Getter
@Setter
@NoArgsConstructor
public class Estatus {

    @Id
    @Column(name = "idEstatus")
    private Short id;

    @Column(nullable = false)
    private Short idFlujo;

    @Column(nullable = false, length = 40)
    private String nombre;

    @Column(nullable = false, length = 255)
    private String descripcion;

    @Column(nullable = false, length = 40)
    private String etiquetaSolicitante;

    @Column(nullable = false)
    private boolean esFinal;

    @Column(nullable = false, length = 10)
    private String relojSla; // CORRE, PAUSADO o DETENIDO
}
