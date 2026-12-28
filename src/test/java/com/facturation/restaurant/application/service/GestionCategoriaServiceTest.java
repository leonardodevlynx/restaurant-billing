package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.model.Categoria;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.CategoriaRepositoryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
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
class GestionCategoriaServiceTest {

    private static final Categoria ENTRADAS = new Categoria(UUID.randomUUID(), "Entradas", 1);
    private static final Categoria POSTRES = new Categoria(UUID.randomUUID(), "Postres", 2);

    @Mock
    private CategoriaRepositoryPort categoriaRepository;
    @Mock
    private AuditoriaPort auditoria;
    @InjectMocks
    private GestionCategoriaService service;

    @Test
    void deberia_agregar_la_categoria_al_final_de_la_carta() {
        when(categoriaRepository.buscarTodas()).thenReturn(List.of(ENTRADAS, POSTRES));
        when(categoriaRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.crearCategoria(" Vinos ")).isEqualTo(new Categoria(null, "Vinos", 3));
    }

    @Test
    void deberia_permitir_corregir_mayusculas_del_propio_nombre() {
        when(categoriaRepository.buscarPorId(ENTRADAS.id())).thenReturn(Optional.of(ENTRADAS));
        when(categoriaRepository.buscarPorNombre("ENTRADAS")).thenReturn(Optional.of(ENTRADAS));
        when(categoriaRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.renombrarCategoria(ENTRADAS.id(), "ENTRADAS").nombre()).isEqualTo("ENTRADAS");
    }

    @Test
    void deberia_rechazar_el_nombre_cuando_es_de_otra_categoria() {
        when(categoriaRepository.buscarPorId(ENTRADAS.id())).thenReturn(Optional.of(ENTRADAS));
        when(categoriaRepository.buscarPorNombre("postres")).thenReturn(Optional.of(POSTRES));

        assertThatThrownBy(() -> service.renombrarCategoria(ENTRADAS.id(), "postres"))
                .extracting("codigo").isEqualTo("CATEGORIA_DUPLICADA");
    }

    @Test
    void deberia_guardar_el_nuevo_orden() {
        when(categoriaRepository.buscarTodas()).thenReturn(List.of(ENTRADAS, POSTRES));
        when(categoriaRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.ordenarCategorias(List.of(POSTRES.id(), ENTRADAS.id())))
                .extracting(Categoria::nombre, Categoria::orden)
                .containsExactly(tuple("Postres", 1),
                        tuple("Entradas", 2));
    }

    @Test
    void deberia_rechazar_el_orden_cuando_falta_una_categoria() {
        when(categoriaRepository.buscarTodas()).thenReturn(List.of(ENTRADAS, POSTRES));

        assertThatThrownBy(() -> service.ordenarCategorias(List.of(POSTRES.id(), POSTRES.id())))
                .extracting("codigo").isEqualTo("ORDEN_DESACTUALIZADO");
        verify(categoriaRepository, never()).guardar(any());
    }

    @Test
    void deberia_impedir_eliminar_la_categoria_cuando_tiene_productos() {
        when(categoriaRepository.buscarPorId(ENTRADAS.id())).thenReturn(Optional.of(ENTRADAS));
        when(categoriaRepository.tieneProductos(ENTRADAS.id())).thenReturn(true);

        assertThatThrownBy(() -> service.eliminarCategoria(ENTRADAS.id()))
                .extracting("codigo").isEqualTo("CATEGORIA_EN_USO");
        verify(categoriaRepository, never()).eliminarPorId(any());
    }
}
