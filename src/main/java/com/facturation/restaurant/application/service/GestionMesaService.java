package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.EstadoMesa;
import com.facturation.restaurant.domain.model.Mesa;
import com.facturation.restaurant.domain.port.in.GestionMesaUseCase;
import com.facturation.restaurant.domain.port.out.MesaRepositoryPort;
import com.facturation.restaurant.domain.port.out.PedidoRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class GestionMesaService implements GestionMesaUseCase {

    private final MesaRepositoryPort mesaRepository;
    private final PedidoRepositoryPort pedidoRepository;

    public GestionMesaService(MesaRepositoryPort mesaRepository,
                              PedidoRepositoryPort pedidoRepository) {
        this.mesaRepository = mesaRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @Override
    public Mesa crearMesa(Mesa mesa) {
        if (mesaRepository.existePorNumero(mesa.getNumero())) {
            throw new DomainException("MESA_DUPLICADA",
                    "Ya existe una mesa con el número: " + mesa.getNumero());
        }
        mesa.setEstado(EstadoMesa.DISPONIBLE);
        return mesaRepository.guardar(mesa);
    }

    @Override
    public Mesa obtenerMesaPorId(UUID id) {
        return mesaRepository.buscarPorId(id)
                .orElseThrow(() -> new DomainException("MESA_NOT_FOUND",
                        "No se encontró la mesa con ID: " + id));
    }

    @Override
    public List<Mesa> listarMesas() {
        return mesaRepository.buscarTodas();
    }

    @Override
    public List<Mesa> listarMesasDisponibles() {
        return mesaRepository.buscarPorEstado(EstadoMesa.DISPONIBLE);
    }

    @Override
    public Mesa actualizarEstadoMesa(UUID id, String nuevoEstado) {
        Mesa mesa = obtenerMesaPorId(id);
        EstadoMesa estado = parsearEstado(nuevoEstado);

        // OCUPADA depende del pedido: marcarla a mano dejaría la mesa ocupada sin cuenta que cerrar
        if (estado == EstadoMesa.OCUPADA) {
            throw new DomainException("ESTADO_NO_PERMITIDO",
                    "La mesa pasa a OCUPADA al crear un pedido, no manualmente");
        }
        if (pedidoRepository.existeActivoPorMesa(id)) {
            throw new DomainException("MESA_CON_PEDIDO_ACTIVO",
                    "La mesa " + mesa.getNumero() + " tiene un pedido en curso");
        }

        mesa.setEstado(estado);
        return mesaRepository.guardar(mesa);
    }

    private static EstadoMesa parsearEstado(String estado) {
        try {
            return EstadoMesa.valueOf(estado);
        } catch (IllegalArgumentException e) {
            throw new DomainException("ESTADO_INVALIDO",
                    "Estado de mesa inválido: " + estado);
        }
    }
}
