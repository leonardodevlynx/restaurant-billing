package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.Categoria;
import com.facturation.restaurant.domain.port.in.GestionCategoriaUseCase;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.CategoriaRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@Transactional
public class GestionCategoriaService implements GestionCategoriaUseCase {

    private final CategoriaRepositoryPort categoriaRepository;
    private final AuditoriaPort auditoria;

    public GestionCategoriaService(CategoriaRepositoryPort categoriaRepository, AuditoriaPort auditoria) {
        this.categoriaRepository = categoriaRepository;
        this.auditoria = auditoria;
    }

    @Override
    public List<Categoria> listarCategorias() {
        return categoriaRepository.buscarTodas();
    }

    @Override
    public Categoria crearCategoria(String nombre) {
        String limpio = nombre.trim();
        validarNombreLibre(limpio, null);

        int ultima = categoriaRepository.buscarTodas().stream().mapToInt(Categoria::orden).max().orElse(0);
        Categoria creada = categoriaRepository.guardar(new Categoria(null, limpio, ultima + 1));
        auditoria.registrar(AccionAuditoria.CATEGORIA_CREADA, limpio);
        return creada;
    }

    @Override
    public Categoria renombrarCategoria(UUID id, String nombre) {
        Categoria actual = buscar(id);
        String limpio = nombre.trim();
        validarNombreLibre(limpio, id);

        Categoria renombrada = categoriaRepository.guardar(new Categoria(id, limpio, actual.orden()));
        auditoria.registrar(AccionAuditoria.CATEGORIA_ACTUALIZADA, actual.nombre() + " → " + limpio);
        return renombrada;
    }

    @Override
    public List<Categoria> ordenarCategorias(List<UUID> ids) {
        Map<UUID, Categoria> actuales = categoriaRepository.buscarTodas().stream()
                .collect(Collectors.toMap(Categoria::id, Function.identity()));

        // Otra persona pudo crear o borrar una categoría mientras se ordenaba la lista
        if (ids.size() != actuales.size() || !new HashSet<>(ids).equals(actuales.keySet())) {
            throw new DomainException("ORDEN_DESACTUALIZADO",
                    "Las categorías cambiaron. Vuelve a cargar la página");
        }

        return IntStream.range(0, ids.size())
                .mapToObj(i -> new Categoria(ids.get(i), actuales.get(ids.get(i)).nombre(), i + 1))
                .map(categoriaRepository::guardar)
                .toList();
    }

    @Override
    public void eliminarCategoria(UUID id) {
        Categoria categoria = buscar(id);
        if (categoriaRepository.tieneProductos(id)) {
            throw new DomainException("CATEGORIA_EN_USO",
                    "La categoría " + categoria.nombre() + " tiene productos. Muévelos a otra antes de eliminarla");
        }
        categoriaRepository.eliminarPorId(id);
        auditoria.registrar(AccionAuditoria.CATEGORIA_ELIMINADA, categoria.nombre());
    }

    private Categoria buscar(UUID id) {
        return categoriaRepository.buscarPorId(id)
                .orElseThrow(() -> new DomainException("CATEGORIA_NOT_FOUND",
                        "No se encontró la categoría con ID: " + id));
    }

    private void validarNombreLibre(String nombre, UUID propia) {
        categoriaRepository.buscarPorNombre(nombre)
                .filter(otra -> !otra.id().equals(propia))
                .ifPresent(otra -> {
                    throw new DomainException("CATEGORIA_DUPLICADA",
                            "Ya existe la categoría " + otra.nombre());
                });
    }
}
