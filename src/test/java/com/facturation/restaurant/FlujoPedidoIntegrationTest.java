package com.facturation.restaurant;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.Categoria;
import com.facturation.restaurant.domain.model.Comprobante;
import com.facturation.restaurant.domain.model.EstadoComprobante;
import com.facturation.restaurant.domain.model.EstadoMesa;
import com.facturation.restaurant.domain.model.EstadoPedido;
import com.facturation.restaurant.domain.model.Mesa;
import com.facturation.restaurant.domain.model.Pedido;
import com.facturation.restaurant.domain.model.Producto;
import com.facturation.restaurant.domain.model.TipoComprobante;
import com.facturation.restaurant.domain.port.in.EmitirComprobanteUseCase;
import com.facturation.restaurant.domain.port.in.GestionCategoriaUseCase;
import com.facturation.restaurant.domain.port.in.GestionMesaUseCase;
import com.facturation.restaurant.domain.port.in.GestionPedidoUseCase;
import com.facturation.restaurant.domain.port.in.GestionProductoUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Recorre los flujos de mozo y caja contra un PostgreSQL real, incluidas las migraciones de Flyway. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlujoPedidoIntegrationTest {

    private static final AtomicInteger NUMERO_MESA = new AtomicInteger(100);

    @Autowired
    private GestionMesaUseCase mesas;
    @Autowired
    private GestionProductoUseCase productos;
    @Autowired
    private GestionCategoriaUseCase categorias;
    @Autowired
    private GestionPedidoUseCase pedidos;
    @Autowired
    private EmitirComprobanteUseCase comprobantes;

    private UUID mesaId;
    private UUID productoId;

    @BeforeEach
    void prepararDatos() {
        mesaId = mesas.crearMesa(
                new Mesa(null, NUMERO_MESA.incrementAndGet(), 4, null, "Salón", null)).getId();
        Categoria categoria = categorias.crearCategoria("Fondos " + mesaId);
        productoId = productos.crearProducto(new Producto(
                null, "Lomo saltado " + mesaId, null, new BigDecimal("59.00"), categoria, null, null)).getId();
    }

    @Test
    void deberia_facturar_y_liberar_la_mesa_cuando_el_pedido_completa_su_flujo() {
        Pedido pedido = pedidoPorPagar();

        Comprobante boleta = comprobantes.emitirComprobante(
                pedido.getId(), TipoComprobante.BOLETA, null, null, null);

        assertThat(boleta.getId()).isNotNull();
        assertThat(boleta.getSerie()).isEqualTo("B001");
        assertThat(boleta.getTotal()).isEqualByComparingTo("118.00");
        assertThat(boleta.getIgvPorcentaje()).isEqualByComparingTo("18");
        assertThat(boleta.getIgv()).isEqualByComparingTo("18.00");
        assertThat(boleta.getEstado()).isEqualTo(EstadoComprobante.PENDIENTE_ENVIO);
        assertThat(pedidos.obtenerPedidoPorId(pedido.getId()).getEstado()).isEqualTo(EstadoPedido.FACTURADO);
        assertThat(mesas.obtenerMesaPorId(mesaId).getEstado()).isEqualTo(EstadoMesa.DISPONIBLE);
    }

    @Test
    void deberia_numerar_correlativamente_cuando_se_emiten_varias_facturas() {
        Comprobante primera = emitirFactura(pedidoPorPagar());
        Comprobante segunda = emitirFactura(pedidoPorPagar());

        assertThat(segunda.getSerie()).isEqualTo(primera.getSerie());
        assertThat(segunda.getNumero()).isEqualTo(primera.getNumero() + 1);
    }

    @Test
    void deberia_impedir_liberar_la_mesa_a_mano_cuando_tiene_un_pedido_activo() {
        pedidos.crearPedido(mesaId, null);

        assertThatThrownBy(() -> mesas.actualizarEstadoMesa(mesaId, EstadoMesa.DISPONIBLE.name()))
                .isInstanceOf(DomainException.class)
                .extracting("codigo").isEqualTo("MESA_CON_PEDIDO_ACTIVO");
    }

    @Test
    void deberia_persistir_los_cambios_cuando_se_agrupan_y_quitan_productos() {
        Pedido pedido = pedidos.crearPedido(mesaId, null);
        pedidos.agregarDetalle(pedido.getId(), productoId, 1, null);
        pedidos.agregarDetalle(pedido.getId(), productoId, 2, null);
        pedidos.agregarDetalle(pedido.getId(), productoId, 1, "Sin cebolla");

        Pedido conDosLineas = pedidos.obtenerPedidoPorId(pedido.getId());
        assertThat(conDosLineas.getDetalles()).hasSize(2);
        assertThat(conDosLineas.getTotal()).isEqualByComparingTo("236.00");

        UUID agrupado = conDosLineas.getDetalles().stream()
                .filter(detalle -> detalle.getObservacion() == null)
                .findFirst().orElseThrow().getId();
        pedidos.quitarDetalle(pedido.getId(), agrupado);

        Pedido conUnaLinea = pedidos.obtenerPedidoPorId(pedido.getId());
        assertThat(conUnaLinea.getDetalles()).hasSize(1);
        assertThat(conUnaLinea.getTotal()).isEqualByComparingTo("59.00");
    }

    @Test
    void deberia_permitir_un_nuevo_pedido_cuando_el_anterior_se_cancela() {
        Pedido cancelado = pedidos.crearPedido(mesaId, null);
        pedidos.cancelarPedido(cancelado.getId());

        Pedido nuevo = pedidos.crearPedido(mesaId, null);

        assertThat(nuevo.getId()).isNotNull().isNotEqualTo(cancelado.getId());
        assertThat(pedidos.obtenerPedidoPorId(cancelado.getId()).getEstado()).isEqualTo(EstadoPedido.CANCELADO);
        assertThat(pedidos.listarPedidosActivos())
                .extracting(Pedido::getId)
                .contains(nuevo.getId())
                .doesNotContain(cancelado.getId());
    }

    private Pedido pedidoPorPagar() {
        Pedido pedido = pedidos.crearPedido(mesaId, null);
        pedidos.agregarDetalle(pedido.getId(), productoId, 2, null);
        pedidos.avanzarEstado(pedido.getId());
        pedidos.avanzarEstado(pedido.getId());
        return pedidos.avanzarEstado(pedido.getId());
    }

    private Comprobante emitirFactura(Pedido pedido) {
        return comprobantes.emitirComprobante(
                pedido.getId(), TipoComprobante.FACTURA, "20123456789", "ACME S.A.C.", null);
    }
}
