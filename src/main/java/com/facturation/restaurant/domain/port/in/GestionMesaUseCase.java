package com.facturation.restaurant.domain.port.in;

import com.facturation.restaurant.domain.model.Mesa;
import java.util.List;
import java.util.UUID;

public interface GestionMesaUseCase {
    Mesa crearMesa(Mesa mesa);
    Mesa obtenerMesaPorId(UUID id);
    /** Mesas en uso en el salón; no incluye las retiradas. */
    List<Mesa> listarMesas();
    List<Mesa> listarTodas();
    List<Mesa> listarMesasDisponibles();
    Mesa actualizarMesa(UUID id, Mesa mesa);
    Mesa cambiarActiva(UUID id, boolean activa);
    Mesa actualizarEstadoMesa(UUID id, String nuevoEstado);
}