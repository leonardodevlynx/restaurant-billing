package com.facturation.restaurant.infrastructure.adapter.out.persistence.mapper;

import com.facturation.restaurant.domain.model.RegistroAuditoria;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.entity.AuditoriaEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AuditoriaPersistenceMapper {

    RegistroAuditoria toDomain(AuditoriaEntity entity);

    AuditoriaEntity toEntity(RegistroAuditoria domain);
}
