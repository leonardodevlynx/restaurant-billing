package com.facturation.restaurant.infrastructure.adapter.out.persistence.repository;

import com.facturation.restaurant.infrastructure.adapter.out.persistence.entity.TasaIgvEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TasaIgvJpaRepository extends JpaRepository<TasaIgvEntity, UUID> {
    List<TasaIgvEntity> findAllByOrderByVigenteDesdeDesc();
    Optional<TasaIgvEntity> findByVigenteDesde(LocalDate vigenteDesde);
    Optional<TasaIgvEntity> findFirstByVigenteDesdeLessThanEqualOrderByVigenteDesdeDesc(LocalDate fecha);
}
