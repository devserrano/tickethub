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

@Entity
@Table(name = "bpmManager")
@Getter
@Setter
@NoArgsConstructor
public class BpmManager {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idBpmManager")
    private Long id;

    @Column(nullable = false)
    private Short idFlujo;

    @Column(nullable = false, updatable = false)
    private Instant creadoEn;
}
