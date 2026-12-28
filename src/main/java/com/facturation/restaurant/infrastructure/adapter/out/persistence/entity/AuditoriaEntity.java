package com.facturation.restaurant.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "auditoria")
public class AuditoriaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Column(name = "username", nullable = false)
    private String username;

    @Column(name = "accion", nullable = false)
    private String accion;

    @Column(name = "detalle", nullable = false)
    private String detalle;
}
