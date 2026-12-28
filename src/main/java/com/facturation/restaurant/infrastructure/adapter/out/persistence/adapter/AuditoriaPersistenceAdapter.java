package com.facturation.restaurant.infrastructure.adapter.out.persistence.adapter;

import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.RegistroAuditoria;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.UsuarioActualPort;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.mapper.AuditoriaPersistenceMapper;
import com.facturation.restaurant.infrastructure.adapter.out.persistence.repository.AuditoriaJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
public class AuditoriaPersistenceAdapter implements AuditoriaPort {

    private final AuditoriaJpaRepository auditoriaJpaRepository;
    private final AuditoriaPersistenceMapper auditoriaPersistenceMapper;
    private final UsuarioActualPort usuarioActual;
    private final Clock reloj;

    @Override
    public void registrar(AccionAuditoria accion, String detalle) {
        RegistroAuditoria registro = new RegistroAuditoria(
                null, LocalDateTime.now(reloj), usuarioActual.username(), accion, detalle);
        auditoriaJpaRepository.save(auditoriaPersistenceMapper.toEntity(registro));
    }

    @Override
    public List<RegistroAuditoria> buscarRecientes(int pagina, int tamano) {
        return auditoriaJpaRepository.findAllByOrderByFechaDescIdDesc(PageRequest.of(pagina, tamano)).stream()
                .map(auditoriaPersistenceMapper::toDomain)
                .toList();
    }
}
