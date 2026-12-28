package com.facturation.restaurant.infrastructure.adapter.out.persistence.repository;

import com.facturation.restaurant.infrastructure.adapter.out.persistence.entity.AuditoriaEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AuditoriaJpaRepository extends JpaRepository<AuditoriaEntity, UUID> {
    List<AuditoriaEntity> findAllByOrderByFechaDescIdDesc(Pageable pagina);
}
