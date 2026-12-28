package com.facturation.restaurant.domain.port.out;

import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.RegistroAuditoria;

import java.util.List;

public interface AuditoriaPort {
    /** Anota la acción a nombre del usuario que tiene la sesión abierta. */
    void registrar(AccionAuditoria accion, String detalle);
    List<RegistroAuditoria> buscarRecientes(int pagina, int tamano);
}
