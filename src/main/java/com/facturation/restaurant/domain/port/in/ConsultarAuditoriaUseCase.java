package com.facturation.restaurant.domain.port.in;

import com.facturation.restaurant.domain.model.RegistroAuditoria;

import java.util.List;

public interface ConsultarAuditoriaUseCase {
    List<RegistroAuditoria> listarRecientes(int pagina, int tamano);
}
