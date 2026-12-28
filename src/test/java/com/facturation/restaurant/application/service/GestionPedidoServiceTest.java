package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.exception.PedidoNotFoundException;
import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.Categoria;
import com.facturation.restaurant.domain.model.DetallePedido;
import com.facturation.restaurant.domain.model.EstadoMesa;
import com.facturation.restaurant.domain.model.EstadoPedido;
import com.facturation.restaurant.domain.model.Mesa;
import com.facturation.restaurant.domain.model.Pedido;
import com.facturation.restaurant.domain.model.Producto;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.MesaRepositoryPort;
import com.facturation.restaurant.domain.port.out.PedidoRepositoryPort;
import com.facturation.restaurant.domain.port.out.ProductoRepositoryPort;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GestionPedidoServiceTest {

    private static final UUID MESA_ID = UUID.randomUUID();
    private static final UUID PEDIDO_ID = UUID.randomUUID();
    private static final UUID PRODUCTO_ID = UUID.randomUUID();

    @Mock
    private PedidoRepositoryPort pedidoRepository;
    @Mock
    private MesaRepositoryPort mesaRepository;
    @Mock
    private ProductoRepositoryPort productoRepository;
    @Mock
    private AuditoriaPort auditoria;
    @InjectMocks
    private GestionPedidoService service;

    @ParameterizedTest
    @EnumSource(value = EstadoMesa.class, names = {"DISPONIBLE", "RESERVADA"})
    void deberia_crear_pedido_y_ocupar_mesa_cuando_la_mesa_esta_libre(EstadoMesa estado) {
        Mesa mesa = mesa(estado);
        when(mesaRepository.buscarPorId(MESA_ID)).thenReturn(Optional.of(mesa));
        when(pedidoRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Pedido pedido = service.crearPedido(MESA_ID, "Sin ají");

        assertThat(pedido.getId()).as("el id lo genera la base de datos").isNull();
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.PENDIENTE);
        assertThat(pedido.getObservacion()).isEqualTo("Sin ají");
        assertThat(mesa.getEstado()).isEqualTo(EstadoMesa.OCUPADA);
        verify(mesaRepository).guardar(mesa);
    }

    @Test
    void deberia_rechazar_pedido_cuando_la_mesa_no_existe() {
        when(mesaRepository.buscarPorId(MESA_ID)).thenReturn(Optional.empty());

        assertCodigo("MESA_NOT_FOUND", () -> service.crearPedido(MESA_ID, null));
    }

    @Test
    void deberia_rechazar_pedido_cuando_la_mesa_esta_ocupada() {
        when(mesaRepository.buscarPorId(MESA_ID)).thenReturn(Optional.of(mesa(EstadoMesa.OCUPADA)));

        assertCodigo("MESA_OCUPADA", () -> service.crearPedido(MESA_ID, null));
        verify(pedidoRepository, never()).guardar(any());
    }

    @Test
    void deberia_rechazar_pedido_cuando_la_mesa_ya_tiene_uno_activo() {
        when(mesaRepository.buscarPorId(MESA_ID)).thenReturn(Optional.of(mesa(EstadoMesa.DISPONIBLE)));
        when(pedidoRepository.existeActivoPorMesa(MESA_ID)).thenReturn(true);

        assertCodigo("MESA_CON_PEDIDO_ACTIVO", () -> service.crearPedido(MESA_ID, null));
        verify(pedidoRepository, never()).guardar(any());
    }

    @Test
    void deberia_actualizar_el_total_cuando_se_agrega_un_producto() {
        givenPedido(EstadoPedido.PENDIENTE);
        when(productoRepository.buscarPorId(PRODUCTO_ID)).thenReturn(Optional.of(producto(true)));
        when(pedidoRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Pedido actualizado = service.agregarDetalle(PEDIDO_ID, PRODUCTO_ID, 3, null);

        assertThat(actualizado.getDetalles()).hasSize(1);
        assertThat(actualizado.getTotal()).isEqualByComparingTo("76.50");
    }

    @Test
    void deberia_rechazar_pedido_cuando_la_mesa_esta_retirada() {
        Mesa retirada = mesa(EstadoMesa.DISPONIBLE);
        retirada.setActiva(false);
        when(mesaRepository.buscarPorId(MESA_ID)).thenReturn(Optional.of(retirada));

        assertCodigo("MESA_RETIRADA", () -> service.crearPedido(MESA_ID, null));
    }

    @Test
    void deberia_rechazar_producto_cuando_esta_retirado_de_la_carta() {
        Producto retirado = producto(true);
        retirado.setActivo(false);
        givenPedido(EstadoPedido.PENDIENTE);
        when(productoRepository.buscarPorId(PRODUCTO_ID)).thenReturn(Optional.of(retirado));

        assertCodigo("PRODUCTO_NO_DISPONIBLE", () -> service.agregarDetalle(PEDIDO_ID, PRODUCTO_ID, 1, null));
    }

    @Test
    void deberia_rechazar_producto_cuando_no_esta_disponible() {
        givenPedido(EstadoPedido.PENDIENTE);
        when(productoRepository.buscarPorId(PRODUCTO_ID)).thenReturn(Optional.of(producto(false)));

        assertCodigo("PRODUCTO_NO_DISPONIBLE", () -> service.agregarDetalle(PEDIDO_ID, PRODUCTO_ID, 1, null));
    }

    @ParameterizedTest
    @CsvSource({"PENDIENTE,PENDIENTE", "PREPARANDO,PREPARANDO", "ENTREGADO,PREPARANDO"})
    void deberia_aceptar_producto_y_volver_a_cocina_si_ya_se_entrego(EstadoPedido actual, EstadoPedido esperado) {
        givenPedido(actual);
        when(productoRepository.buscarPorId(PRODUCTO_ID)).thenReturn(Optional.of(producto(true)));
        when(pedidoRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.agregarDetalle(PEDIDO_ID, PRODUCTO_ID, 1, null).getEstado()).isEqualTo(esperado);
    }

    @Test
    void deberia_sumar_la_cantidad_cuando_se_repite_producto_y_observacion() {
        givenPedido(EstadoPedido.PENDIENTE);
        when(productoRepository.buscarPorId(PRODUCTO_ID)).thenReturn(Optional.of(producto(true)));
        when(pedidoRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        service.agregarDetalle(PEDIDO_ID, PRODUCTO_ID, 1, null);
        service.agregarDetalle(PEDIDO_ID, PRODUCTO_ID, 2, "  ");
        Pedido pedido = service.agregarDetalle(PEDIDO_ID, PRODUCTO_ID, 1, "Sin ají");

        assertThat(pedido.getDetalles())
                .extracting(DetallePedido::getCantidad, DetallePedido::getObservacion)
                .containsExactly(tuple(3, null), tuple(1, "Sin ají"));
        assertThat(pedido.getTotal()).isEqualByComparingTo("102.00");
    }

    @Test
    void deberia_crear_otra_linea_cuando_el_precio_cambio() {
        Pedido pedido = givenPedido(EstadoPedido.PENDIENTE);
        pedido.getDetalles().add(new DetallePedido(null, producto(true), 1, BigDecimal.TEN, null));
        when(productoRepository.buscarPorId(PRODUCTO_ID)).thenReturn(Optional.of(producto(true)));
        when(pedidoRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Pedido actualizado = service.agregarDetalle(PEDIDO_ID, PRODUCTO_ID, 1, null);

        assertThat(actualizado.getDetalles()).hasSize(2);
        assertThat(actualizado.getTotal()).isEqualByComparingTo("35.50");
    }

    @Test
    void deberia_recalcular_el_total_cuando_se_quita_un_detalle() {
        UUID detalleId = UUID.randomUUID();
        Pedido pedido = givenPedido(EstadoPedido.PENDIENTE);
        pedido.getDetalles().add(new DetallePedido(detalleId, producto(true), 1, BigDecimal.TEN, null));
        pedido.getDetalles().add(new DetallePedido(UUID.randomUUID(), producto(true), 1, BigDecimal.ONE, null));
        when(pedidoRepository.guardar(pedido)).thenReturn(pedido);

        Pedido actualizado = service.quitarDetalle(PEDIDO_ID, detalleId);

        assertThat(actualizado.getDetalles()).hasSize(1);
        assertThat(actualizado.getTotal()).isEqualByComparingTo("1");
        verify(auditoria).registrar(AccionAuditoria.PEDIDO_PRODUCTO_QUITADO, "Mesa 5: 1 x Ceviche");
    }

    @Test
    void deberia_rechazar_quitar_cuando_el_detalle_no_es_del_pedido() {
        givenPedido(EstadoPedido.PENDIENTE);

        assertCodigo("DETALLE_NOT_FOUND", () -> service.quitarDetalle(PEDIDO_ID, UUID.randomUUID()));
        verify(pedidoRepository, never()).guardar(any());
    }

    @ParameterizedTest
    @EnumSource(value = EstadoPedido.class, names = "PENDIENTE", mode = EnumSource.Mode.EXCLUDE)
    void deberia_rechazar_quitar_cuando_el_pedido_no_esta_pendiente(EstadoPedido estado) {
        givenPedido(estado);

        assertCodigo("PEDIDO_NO_EDITABLE", () -> service.quitarDetalle(PEDIDO_ID, UUID.randomUUID()));
    }

    @ParameterizedTest
    @EnumSource(value = EstadoPedido.class, names = {"POR_PAGAR", "FACTURADO", "CANCELADO"})
    void deberia_rechazar_producto_cuando_la_cuenta_ya_se_pidio_o_cerro(EstadoPedido estado) {
        givenPedido(estado);

        assertCodigo("PEDIDO_NO_EDITABLE", () -> service.agregarDetalle(PEDIDO_ID, PRODUCTO_ID, 1, null));
    }

    @ParameterizedTest
    @CsvSource({"PENDIENTE,PREPARANDO", "PREPARANDO,ENTREGADO", "ENTREGADO,POR_PAGAR"})
    void deberia_pasar_al_siguiente_estado_cuando_la_transicion_es_valida(EstadoPedido actual, EstadoPedido siguiente) {
        Pedido pedido = givenPedido(actual);
        pedido.getDetalles().add(new DetallePedido(null, producto(true), 1, BigDecimal.TEN, null));
        when(pedidoRepository.guardar(pedido)).thenReturn(pedido);

        assertThat(service.avanzarEstado(PEDIDO_ID).getEstado()).isEqualTo(siguiente);
    }

    @ParameterizedTest
    @EnumSource(value = EstadoPedido.class, names = {"POR_PAGAR", "FACTURADO", "CANCELADO"})
    void deberia_rechazar_el_avance_cuando_solo_queda_facturar(EstadoPedido estado) {
        givenPedido(estado);

        assertCodigo("TRANSICION_INVALIDA", () -> service.avanzarEstado(PEDIDO_ID));
    }

    @Test
    void deberia_rechazar_el_avance_cuando_el_pedido_esta_vacio() {
        givenPedido(EstadoPedido.PENDIENTE);

        assertCodigo("PEDIDO_VACIO", () -> service.avanzarEstado(PEDIDO_ID));
        verify(pedidoRepository, never()).guardar(any());
    }

    @Test
    void deberia_conservar_pedido_como_cancelado_y_liberar_mesa_cuando_se_cancela() {
        Pedido pedido = givenPedido(EstadoPedido.PENDIENTE);

        service.cancelarPedido(PEDIDO_ID);

        assertThat(pedido.getMesa().getEstado()).isEqualTo(EstadoMesa.DISPONIBLE);
        verify(mesaRepository).guardar(pedido.getMesa());
        assertThat(pedido.getEstado()).isEqualTo(EstadoPedido.CANCELADO);
        verify(pedidoRepository).guardar(pedido);
    }

    @ParameterizedTest
    @EnumSource(value = EstadoPedido.class, names = "PENDIENTE", mode = EnumSource.Mode.EXCLUDE)
    void deberia_rechazar_la_cancelacion_cuando_el_pedido_no_esta_pendiente(EstadoPedido estado) {
        givenPedido(estado);

        assertCodigo("PEDIDO_NO_CANCELABLE", () -> service.cancelarPedido(PEDIDO_ID));
        verify(pedidoRepository, never()).guardar(any());
    }

    @Test
    void deberia_fallar_cuando_el_pedido_no_existe() {
        when(pedidoRepository.buscarPorId(PEDIDO_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.obtenerPedidoPorId(PEDIDO_ID))
                .isInstanceOf(PedidoNotFoundException.class);
    }

    private Pedido givenPedido(EstadoPedido estado) {
        Pedido pedido = new Pedido(PEDIDO_ID, mesa(EstadoMesa.OCUPADA), estado, LocalDateTime.now());
        when(pedidoRepository.buscarPorId(PEDIDO_ID)).thenReturn(Optional.of(pedido));
        return pedido;
    }

    private static Mesa mesa(EstadoMesa estado) {
        return new Mesa(MESA_ID, 5, 4, estado, "Salón", true);
    }

    private static Producto producto(boolean disponible) {
        return new Producto(PRODUCTO_ID, "Ceviche", null, new BigDecimal("25.50"), new Categoria(null, "Entradas", 1),
                disponible, true);
    }

    private static void assertCodigo(String codigo, ThrowingCallable accion) {
        assertThatThrownBy(accion)
                .isInstanceOf(DomainException.class)
                .extracting("codigo").isEqualTo(codigo);
    }
}
