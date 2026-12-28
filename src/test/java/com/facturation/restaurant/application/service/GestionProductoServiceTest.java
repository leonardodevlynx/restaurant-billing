package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.Categoria;
import com.facturation.restaurant.domain.model.Producto;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.CategoriaRepositoryPort;
import com.facturation.restaurant.domain.port.out.ProductoRepositoryPort;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GestionProductoServiceTest {

    private static final UUID ID = UUID.randomUUID();
    private static final Categoria FONDOS = new Categoria(UUID.randomUUID(), "Fondos", 1);

    @Mock
    private ProductoRepositoryPort productoRepository;
    @Mock
    private CategoriaRepositoryPort categoriaRepository;
    @Mock
    private AuditoriaPort auditoria;
    @InjectMocks
    private GestionProductoService service;

    @Test
    void deberia_crear_el_producto_en_la_carta_y_disponible() {
        when(categoriaRepository.buscarPorId(FONDOS.id())).thenReturn(Optional.of(FONDOS));
        when(productoRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Producto creado = service.crearProducto(cambios(" Lomo saltado ", "45.00"));

        assertThat(creado.getNombre()).isEqualTo("Lomo saltado");
        assertThat(creado.getCategoria()).isEqualTo(FONDOS);
        assertThat(creado.sePuedePedir()).isTrue();
        verify(auditoria).registrar(AccionAuditoria.PRODUCTO_CREADO, "Lomo saltado a S/ 45.00");
    }

    @Test
    void deberia_rechazar_el_producto_cuando_la_categoria_no_existe() {
        when(categoriaRepository.buscarPorId(FONDOS.id())).thenReturn(Optional.empty());

        assertCodigo("CATEGORIA_NOT_FOUND", () -> service.crearProducto(cambios("Lomo", "45.00")));
    }

    @ParameterizedTest
    @CsvSource({"true,Ya existe", "false,Devuélvelo a la carta"})
    void deberia_explicar_el_nombre_repetido_segun_siga_en_la_carta(boolean activo, String mensaje) {
        Producto otro = producto(true, activo);
        otro.setId(UUID.randomUUID());
        when(productoRepository.buscarPorNombre("Lomo")).thenReturn(Optional.of(otro));

        assertThatThrownBy(() -> service.crearProducto(cambios("Lomo", "45.00")))
                .hasMessageContaining(mensaje)
                .extracting("codigo").isEqualTo("PRODUCTO_DUPLICADO");
    }

    @Test
    void deberia_conservar_agotado_el_producto_cuando_se_edita_y_auditar_el_precio() {
        Producto agotado = producto(false, true);
        when(productoRepository.buscarPorId(ID)).thenReturn(Optional.of(agotado));
        when(productoRepository.buscarPorNombre("Lomo")).thenReturn(Optional.of(agotado));
        when(categoriaRepository.buscarPorId(FONDOS.id())).thenReturn(Optional.of(FONDOS));
        when(productoRepository.guardar(agotado)).thenReturn(agotado);

        Producto editado = service.actualizarProducto(ID, cambios("Lomo", "48.00"));

        assertThat(editado.getDisponible()).isFalse();
        verify(auditoria).registrar(AccionAuditoria.PRODUCTO_ACTUALIZADO, "Lomo: S/ 45.00 → S/ 48.00");
    }

    @Test
    void deberia_separar_carta_disponibles_y_retirados() {
        Producto normal = producto(true, true);
        Producto agotado = producto(false, true);
        Producto retirado = producto(true, false);
        when(productoRepository.buscarTodos()).thenReturn(List.of(normal, agotado, retirado));

        assertThat(service.listarProductosDisponibles()).containsExactly(normal);
        assertThat(service.listarProductos()).containsExactly(normal, agotado);
        assertThat(service.listarTodos()).hasSize(3);
    }

    private static Producto producto(boolean disponible, boolean activo) {
        return new Producto(ID, "Lomo", null, new BigDecimal("45.00"), FONDOS, disponible, activo);
    }

    private static Producto cambios(String nombre, String precio) {
        return new Producto(null, nombre, null, new BigDecimal(precio),
                new Categoria(FONDOS.id(), null, null), null, null);
    }

    private void assertCodigo(String codigo, ThrowingCallable accion) {
        assertThatThrownBy(accion).isInstanceOf(DomainException.class).extracting("codigo").isEqualTo(codigo);
        verify(productoRepository, never()).guardar(any());
    }
}
