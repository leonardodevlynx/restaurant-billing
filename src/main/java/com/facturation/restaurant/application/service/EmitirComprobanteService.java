package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.*;
import com.facturation.restaurant.domain.port.in.EmitirComprobanteUseCase;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.ComprobanteRepositoryPort;
import com.facturation.restaurant.domain.port.out.PedidoRepositoryPort;
import com.facturation.restaurant.domain.port.out.TasaIgvRepositoryPort;
import com.facturation.restaurant.domain.port.out.MesaRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@Transactional
public class EmitirComprobanteService implements EmitirComprobanteUseCase {

    private final ComprobanteRepositoryPort comprobanteRepository;
    private final PedidoRepositoryPort pedidoRepository;
    private final MesaRepositoryPort mesaRepository;
    private final TasaIgvRepositoryPort tasaIgvRepository;
    private final AuditoriaPort auditoria;
    private final Clock reloj;

    public EmitirComprobanteService(ComprobanteRepositoryPort comprobanteRepository,
                                    PedidoRepositoryPort pedidoRepository,
                                    MesaRepositoryPort mesaRepository,
                                    TasaIgvRepositoryPort tasaIgvRepository,
                                    AuditoriaPort auditoria,
                                    Clock reloj) {
        this.comprobanteRepository = comprobanteRepository;
        this.pedidoRepository = pedidoRepository;
        this.mesaRepository = mesaRepository;
        this.tasaIgvRepository = tasaIgvRepository;
        this.auditoria = auditoria;
        this.reloj = reloj;
    }

    @Override
    public Comprobante emitirComprobante(UUID pedidoId, TipoComprobante tipo,
                                         String rucCliente, String razonSocial,
                                         String dniCliente) {
        validarDatosCliente(tipo, rucCliente, razonSocial, dniCliente);

        Pedido pedido = pedidoRepository.buscarPorId(pedidoId)
                .orElseThrow(() -> new DomainException("PEDIDO_NOT_FOUND",
                        "No se encontró el pedido con ID: " + pedidoId));

        if (pedido.getEstado() != EstadoPedido.POR_PAGAR) {
            throw new DomainException("PEDIDO_NO_COBRABLE",
                    "Solo se pueden facturar pedidos en estado POR_PAGAR");
        }
        if (pedido.getTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new DomainException("PEDIDO_SIN_MONTO",
                    "No se puede facturar un pedido con total S/ 0");
        }

        LocalDateTime fechaEmision = LocalDateTime.now(reloj);
        BigDecimal porcentajeIgv = porcentajeIgvVigente(fechaEmision.toLocalDate());

        // Serie según tipo de comprobante
        String serie = tipo == TipoComprobante.FACTURA ? "F001" : "B001";
        Integer ultimoNumero = comprobanteRepository.obtenerUltimoNumero(serie);
        Integer nuevoNumero = ultimoNumero + 1;

        Comprobante comprobante = new Comprobante();
        comprobante.setPedido(pedido);
        comprobante.setTipo(tipo);
        comprobante.setSerie(serie);
        comprobante.setNumero(nuevoNumero);
        // Solo se guarda el documento que corresponde al tipo de comprobante
        if (tipo == TipoComprobante.FACTURA) {
            comprobante.setRucCliente(rucCliente);
        } else if (StringUtils.hasText(dniCliente)) {
            comprobante.setDniCliente(dniCliente);
        }
        comprobante.setRazonSocialCliente(razonSocial);
        comprobante.calcularMontos(pedido.getTotal(), porcentajeIgv);
        comprobante.setEstado(EstadoComprobante.PENDIENTE_ENVIO);
        comprobante.setFechaEmision(fechaEmision);

        // Actualiza estado del pedido y libera la mesa
        pedido.setEstado(EstadoPedido.FACTURADO);
        pedidoRepository.guardar(pedido);

        Mesa mesa = pedido.getMesa();
        mesa.setEstado(EstadoMesa.DISPONIBLE);
        mesaRepository.guardar(mesa);

        auditoria.registrar(AccionAuditoria.COMPROBANTE_EMITIDO, "%s %s-%d, mesa %d, S/ %s".formatted(
                tipo, serie, nuevoNumero, mesa.getNumero(), comprobante.getTotal()));
        return comprobanteRepository.guardar(comprobante);
    }

    @Override
    public Comprobante obtenerComprobantePorId(UUID id) {
        return comprobanteRepository.buscarPorId(id)
                .orElseThrow(() -> new DomainException("COMPROBANTE_NOT_FOUND",
                        "No se encontró el comprobante con ID: " + id));
    }

    @Override
    public Comprobante reenviarComprobante(UUID id) {
        Comprobante comprobante = obtenerComprobantePorId(id);
        if (comprobante.getEstado() == EstadoComprobante.ACEPTADO) {
            throw new DomainException("COMPROBANTE_YA_ACEPTADO",
                    "El comprobante ya fue aceptado por SUNAT");
        }
        comprobante.setEstado(EstadoComprobante.PENDIENTE_ENVIO);
        return comprobanteRepository.guardar(comprobante);
    }

    private BigDecimal porcentajeIgvVigente(LocalDate fecha) {
        return tasaIgvRepository.buscarVigente(fecha)
                .orElseThrow(() -> new DomainException("IGV_NO_CONFIGURADO",
                        "No hay una tasa de IGV vigente para el " + fecha))
                .porcentaje();
    }

    private void validarDatosCliente(TipoComprobante tipo, String rucCliente,
                                     String razonSocial, String dniCliente) {
        if (tipo == null) {
            throw new DomainException("TIPO_REQUERIDO",
                    "El tipo de comprobante es obligatorio");
        }
        switch (tipo) {
            case FACTURA -> validarDatosFactura(rucCliente, razonSocial);
            case BOLETA -> validarDatosBoleta(dniCliente);
            default -> throw new DomainException("TIPO_NO_SOPORTADO",
                    "Solo se pueden emitir comprobantes de tipo FACTURA o BOLETA");
        }
    }

    private void validarDatosFactura(String rucCliente, String razonSocial) {
        if (!DocumentoIdentidad.esRucValido(rucCliente)) {
            throw new DomainException("RUC_INVALIDO", "El RUC debe tener 11 dígitos");
        }
        if (!StringUtils.hasText(razonSocial)) {
            throw new DomainException("RAZON_SOCIAL_REQUERIDA",
                    "La factura requiere la razón social del cliente");
        }
    }

    private void validarDatosBoleta(String dniCliente) {
        // El DNI es opcional en una boleta; si se envía, debe ser válido
        if (StringUtils.hasText(dniCliente) && !DocumentoIdentidad.esDniValido(dniCliente)) {
            throw new DomainException("DNI_INVALIDO", "El DNI debe tener 8 dígitos");
        }
    }
}
