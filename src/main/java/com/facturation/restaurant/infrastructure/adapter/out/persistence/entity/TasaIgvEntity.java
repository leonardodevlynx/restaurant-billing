package com.facturation.restaurant.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "tasas_igv")
public class TasaIgvEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "porcentaje", nullable = false)
    private BigDecimal porcentaje;

    @Column(name = "vigente_desde", nullable = false, unique = true)
    private LocalDate vigenteDesde;
}
