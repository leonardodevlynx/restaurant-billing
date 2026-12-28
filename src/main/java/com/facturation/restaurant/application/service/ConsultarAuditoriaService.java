package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.model.RegistroAuditoria;
import com.facturation.restaurant.domain.port.in.ConsultarAuditoriaUseCase;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ConsultarAuditoriaService implements ConsultarAuditoriaUseCase {

    private final AuditoriaPort auditoria;

    public ConsultarAuditoriaService(AuditoriaPort auditoria) {
        this.auditoria = auditoria;
    }

    @Override
    public List<RegistroAuditoria> listarRecientes(int pagina, int tamano) {
        return auditoria.buscarRecientes(pagina, tamano);
    }
}
