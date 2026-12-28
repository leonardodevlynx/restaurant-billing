package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.Comprobante;
import com.facturation.restaurant.domain.model.EstadoComprobante;
import com.facturation.restaurant.domain.model.EstadoMesa;
import com.facturation.restaurant.domain.model.EstadoPedido;
import com.facturation.restaurant.domain.model.Mesa;
import com.facturation.restaurant.domain.model.Pedido;
import com.facturation.restaurant.domain.model.TasaIgv;
import com.facturation.restaurant.domain.model.TipoComprobante;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.ComprobanteRepositoryPort;
import com.facturation.restaurant.domain.port.out.MesaRepositoryPort;
import com.facturation.restaurant.domain.port.out.PedidoRepositoryPort;
import com.facturation.restaurant.domain.port.out.TasaIgvRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmitirComprobanteServiceTest {

    private static final UUID PEDIDO_ID = UUID.randomUUID();
    private static final String RUC = "20123456789";
    private static final String RAZON_SOCIAL = "ACME S.A.C.";
    private static final String DNI = "12345678";

    @Mock
    private ComprobanteRepositoryPort comprobanteRepository;
    @Mock
    private PedidoRepositoryPort pedidoRepository;
    @Mock
    private MesaRepositoryPort mesaRepository;
    @Mock
    private TasaIgvRepositoryPort tasaIgvRepository;
    @Mock
    private AuditoriaPort auditoria;
    @Spy
    private Clock reloj = Clock.fixed(Instant.parse("2027-01-01T05:00:00Z"), ZoneId.of("America/Lima"));
    @InjectMocks
    private EmitirComprobanteService service;

    @ParameterizedTest
    @CsvSource({"FACTURA,F001", "BOLETA,B001"})
    void deberia_emitir_con_serie_y_correlativo_cuando_los_datos_son_validos(TipoComprobante tipo, String serie) {
        Pedido pedido = givenPedido(EstadoPedido.POR_PAGAR, "118.00");
        when(comprobanteRepository.obtenerUltimoNumero(serie)).thenReturn(41);
        when(comprobanteRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Comprobante emitido = service.emitirComprobante(PEDIDO_ID, tipo, RUC, RAZON_SOCIAL, DNI);

        assertThat(emitido.getSerie()).isEqualTo(serie);
        assertThat(emitido.getNumero()).isEqualTo(42);
        assertThat(emitido.getValorVenta()).isEqualByComparingTo("100.00");
        assertThat(emitido.getEstado()).isEqualTo(EstadoComprobante.PENDIENTE_ENVIO);
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.FACTURADO);
        assertThat(pedido.getMesa().getEstado()).isEqualTo(EstadoMesa.DISPONIBLE);
        verify(pedidoRepository).guardar(pedido);
        verify(mesaRepository).guardar(pedido.getMesa());
    }

    @Test
    void deberia_guardar_solo_el_documento_del_tipo_cuando_llegan_ambos() {
        givenPedido(EstadoPedido.POR_PAGAR, "50.00");
        when(comprobanteRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Comprobante boleta = service.emitirComprobante(PEDIDO_ID, TipoComprobante.BOLETA, RUC, null, DNI);

        assertThat(boleta.getDniCliente()).isEqualTo(DNI);
        assertThat(boleta.getRucCliente()).isNull();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " "})
    void deberia_emitir_boleta_sin_dni_cuando_el_cliente_no_lo_entrega(String dni) {
        givenPedido(EstadoPedido.POR_PAGAR, "50.00");
        when(comprobanteRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Comprobante boleta = service.emitirComprobante(PEDIDO_ID, TipoComprobante.BOLETA, null, null, dni);

        assertThat(boleta.getDniCliente()).isNull();
    }

    @ParameterizedTest
    @CsvSource(nullValues = "null", value = {
            "null,         null,        null,  null,      TIPO_REQUERIDO",
            "NOTA_CREDITO, 20123456789, ACME,  null,      TIPO_NO_SOPORTADO",
            "NOTA_DEBITO,  20123456789, ACME,  null,      TIPO_NO_SOPORTADO",
            "FACTURA,      null,        ACME,  null,      RUC_INVALIDO",
            "FACTURA,      123,         ACME,  null,      RUC_INVALIDO",
            "FACTURA,      2012345678A, ACME,  null,      RUC_INVALIDO",
            "FACTURA,      20123456789, null,  null,      RAZON_SOCIAL_REQUERIDA",
            "FACTURA,      20123456789, ' ',   null,      RAZON_SOCIAL_REQUERIDA",
            "BOLETA,       null,        null,  1234567,   DNI_INVALIDO",
            "BOLETA,       null,        null,  1234567X,  DNI_INVALIDO"
    })
    void deberia_rechazar_la_emision_cuando_los_datos_del_cliente_son_invalidos(
            TipoComprobante tipo, String ruc, String razonSocial, String dni, String codigo) {
        assertRechazo(codigo, tipo, ruc, razonSocial, dni);
    }

    @ParameterizedTest
    @EnumSource(value = EstadoPedido.class, names = "POR_PAGAR", mode = EnumSource.Mode.EXCLUDE)
    void deberia_rechazar_la_emision_cuando_el_pedido_no_esta_por_pagar(EstadoPedido estado) {
        givenPedido(estado, "50.00");

        assertRechazo("PEDIDO_NO_COBRABLE", TipoComprobante.BOLETA, null, null, null);
    }

    @Test
    void deberia_rechazar_la_emision_cuando_el_total_es_cero() {
        givenPedido(EstadoPedido.POR_PAGAR, "0.00");

        assertRechazo("PEDIDO_SIN_MONTO", TipoComprobante.BOLETA, null, null, null);
    }

    @Test
    void deberia_rechazar_el_reenvio_cuando_sunat_ya_acepto_el_comprobante() {
        UUID id = UUID.randomUUID();
        Comprobante aceptado = new Comprobante();
        aceptado.setEstado(EstadoComprobante.ACEPTADO);
        when(comprobanteRepository.buscarPorId(id)).thenReturn(Optional.of(aceptado));

        assertThatThrownBy(() -> service.reenviarComprobante(id))
                .isInstanceOf(DomainException.class)
                .extracting("codigo").isEqualTo("COMPROBANTE_YA_ACEPTADO");
    }

    @Test
    void deberia_usar_la_tasa_vigente_en_la_fecha_de_emision() {
        givenPedido(EstadoPedido.POR_PAGAR, "115.00");
        when(tasaIgvRepository.buscarVigente(LocalDate.of(2027, 1, 1))).thenReturn(Optional.of(tasa("15.00")));
        when(comprobanteRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Comprobante boleta = service.emitirComprobante(PEDIDO_ID, TipoComprobante.BOLETA, null, null, null);

        assertThat(boleta.getIgvPorcentaje()).isEqualByComparingTo("15");
        assertThat(boleta.getValorVenta()).isEqualByComparingTo("100.00");
        assertThat(boleta.getIgv()).isEqualByComparingTo("15.00");
    }

    @Test
    void deberia_rechazar_la_emision_cuando_no_hay_tasa_vigente() {
        givenPedido(EstadoPedido.POR_PAGAR, "50.00");
        when(tasaIgvRepository.buscarVigente(any())).thenReturn(Optional.empty());

        assertRechazo("IGV_NO_CONFIGURADO", TipoComprobante.BOLETA, null, null, null);
    }

    private static TasaIgv tasa(String porcentaje) {
        return new TasaIgv(UUID.randomUUID(), new BigDecimal(porcentaje), LocalDate.of(2011, 3, 1));
    }

    private Pedido givenPedido(EstadoPedido estado, String total) {
        Mesa mesa = new Mesa(UUID.randomUUID(), 5, 4, EstadoMesa.OCUPADA, "Salón", true);
        Pedido pedido = new Pedido(PEDIDO_ID, mesa, estado, LocalDateTime.now());
        pedido.setTotal(new BigDecimal(total));
        when(pedidoRepository.buscarPorId(PEDIDO_ID)).thenReturn(Optional.of(pedido));
        lenient().when(tasaIgvRepository.buscarVigente(any())).thenReturn(Optional.of(tasa("18.00")));
        return pedido;
    }

    private void assertRechazo(String codigo, TipoComprobante tipo, String ruc, String razonSocial, String dni) {
        assertThatThrownBy(() -> service.emitirComprobante(PEDIDO_ID, tipo, ruc, razonSocial, dni))
                .isInstanceOf(DomainException.class)
                .extracting("codigo").isEqualTo(codigo);
        verify(comprobanteRepository, never()).guardar(any());
    }
}
