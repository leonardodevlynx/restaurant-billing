package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.EstadoMesa;
import com.facturation.restaurant.domain.model.Mesa;
import com.facturation.restaurant.domain.port.in.GestionMesaUseCase;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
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
    private final AuditoriaPort auditoria;

    public GestionMesaService(MesaRepositoryPort mesaRepository,
                              PedidoRepositoryPort pedidoRepository,
                              AuditoriaPort auditoria) {
        this.mesaRepository = mesaRepository;
        this.pedidoRepository = pedidoRepository;
        this.auditoria = auditoria;
    }

    @Override
    public Mesa crearMesa(Mesa mesa) {
        validarNumeroLibre(mesa.getNumero());
        mesa.setZona(mesa.getZona().trim());
        mesa.setEstado(EstadoMesa.DISPONIBLE);
        mesa.setActiva(true);
        auditoria.registrar(AccionAuditoria.MESA_CREADA, "Mesa " + mesa.getNumero() + ", " + mesa.getZona());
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
        return mesaRepository.buscarTodas().stream().filter(Mesa::getActiva).toList();
    }

    @Override
    public List<Mesa> listarTodas() {
        return mesaRepository.buscarTodas();
    }

    @Override
    public List<Mesa> listarMesasDisponibles() {
        return mesaRepository.buscarPorEstado(EstadoMesa.DISPONIBLE).stream()
                .filter(Mesa::getActiva)
                .toList();
    }

    @Override
    public Mesa actualizarMesa(UUID id, Mesa cambios) {
        Mesa mesa = obtenerMesaPorId(id);
        if (!mesa.getNumero().equals(cambios.getNumero())) {
            validarNumeroLibre(cambios.getNumero());
        }
        mesa.setNumero(cambios.getNumero());
        mesa.setCapacidad(cambios.getCapacidad());
        mesa.setZona(cambios.getZona().trim());
        auditoria.registrar(AccionAuditoria.MESA_ACTUALIZADA, "Mesa %d, %s, %d personas"
                .formatted(mesa.getNumero(), mesa.getZona(), mesa.getCapacidad()));
        return mesaRepository.guardar(mesa);
    }

    @Override
    public Mesa cambiarActiva(UUID id, boolean activa) {
        Mesa mesa = obtenerMesaPorId(id);
        // Retirar una mesa ocupada o reservada la escondería con clientes de por medio
        if (!activa && mesa.getEstado() != EstadoMesa.DISPONIBLE) {
            throw new DomainException("MESA_EN_USO",
                    "La mesa " + mesa.getNumero() + " está ocupada o reservada. Libérala antes de retirarla");
        }
        mesa.setActiva(activa);
        auditoria.registrar(activa ? AccionAuditoria.MESA_RESTAURADA : AccionAuditoria.MESA_RETIRADA,
                "Mesa " + mesa.getNumero());
        return mesaRepository.guardar(mesa);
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
        if (!mesa.getActiva()) {
            throw new DomainException("MESA_RETIRADA",
                    "La mesa " + mesa.getNumero() + " está retirada del salón");
        }
        if (pedidoRepository.existeActivoPorMesa(id)) {
            throw new DomainException("MESA_CON_PEDIDO_ACTIVO",
                    "La mesa " + mesa.getNumero() + " tiene un pedido en curso");
        }

        mesa.setEstado(estado);
        return mesaRepository.guardar(mesa);
    }

    private void validarNumeroLibre(Integer numero) {
        if (mesaRepository.existePorNumero(numero)) {
            throw new DomainException("MESA_DUPLICADA",
                    "Ya existe una mesa con el número: " + numero);
        }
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
