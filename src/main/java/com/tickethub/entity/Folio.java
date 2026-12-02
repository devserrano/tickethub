package com.tickethub.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** Lo más importante de un folio de cualquier flujo (tabla `docGeneral`). El resto vive en FolioDetalle. */
@Entity
@Table(name = "docGeneral")
@Getter
@Setter
@NoArgsConstructor
public class Folio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idFolio")
    private Long id;

    @Column(nullable = false)
    private Short idFlujo;

    @Column(nullable = false)
    private Short idEstatus;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false)
    private Long idCreador;

    /** Bloqueo optimista: si dos personas cambian el folio a la vez, la segunda recibe un error (409). */
    @Version
    @Column(nullable = false)
    private Long version;

    @Column(nullable = false)
    private Long idBpmManager;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant actualizadoEn;
}
