package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.Categoria;
import com.facturation.restaurant.domain.model.Producto;
import com.facturation.restaurant.domain.port.in.GestionProductoUseCase;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.CategoriaRepositoryPort;
import com.facturation.restaurant.domain.port.out.ProductoRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class GestionProductoService implements GestionProductoUseCase {

    private final ProductoRepositoryPort productoRepository;
    private final CategoriaRepositoryPort categoriaRepository;
    private final AuditoriaPort auditoria;

    public GestionProductoService(ProductoRepositoryPort productoRepository,
                                  CategoriaRepositoryPort categoriaRepository,
                                  AuditoriaPort auditoria) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.auditoria = auditoria;
    }

    @Override
    public Producto crearProducto(Producto producto) {
        producto.setNombre(producto.getNombre().trim());
        validarNombreLibre(producto.getNombre(), null);

        producto.setCategoria(resolverCategoria(producto));
        producto.setDisponible(true);
        producto.setActivo(true);
        Producto creado = productoRepository.guardar(producto);
        auditoria.registrar(AccionAuditoria.PRODUCTO_CREADO,
                creado.getNombre() + " a S/ " + creado.getPrecio());
        return creado;
    }

    @Override
    public Producto obtenerProductoPorId(UUID id) {
        return productoRepository.buscarPorId(id)
                .orElseThrow(() -> new DomainException("PRODUCTO_NOT_FOUND",
                        "No se encontró el producto con ID: " + id));
    }

    @Override
    public List<Producto> listarProductos() {
        return productoRepository.buscarTodos().stream().filter(Producto::getActivo).toList();
    }

    @Override
    public List<Producto> listarTodos() {
        return productoRepository.buscarTodos();
    }

    @Override
    public List<Producto> listarProductosDisponibles() {
        return productoRepository.buscarTodos().stream().filter(Producto::sePuedePedir).toList();
    }

    @Override
    public Producto actualizarProducto(UUID id, Producto cambios) {
        Producto existente = obtenerProductoPorId(id);
        String nombre = cambios.getNombre().trim();
        validarNombreLibre(nombre, id);
        String detalle = describirCambio(existente, nombre, cambios);

        existente.setNombre(nombre);
        existente.setDescripcion(cambios.getDescripcion());
        existente.setPrecio(cambios.getPrecio());
        existente.setCategoria(resolverCategoria(cambios));
        Producto guardado = productoRepository.guardar(existente);
        auditoria.registrar(AccionAuditoria.PRODUCTO_ACTUALIZADO, detalle);
        return guardado;
    }

    @Override
    public Producto cambiarDisponible(UUID id, boolean disponible) {
        Producto producto = obtenerProductoPorId(id);
        producto.setDisponible(disponible);
        auditoria.registrar(disponible ? AccionAuditoria.PRODUCTO_REPUESTO : AccionAuditoria.PRODUCTO_AGOTADO,
                producto.getNombre());
        return productoRepository.guardar(producto);
    }

    @Override
    public Producto cambiarActivo(UUID id, boolean activo) {
        // No se borra: los pedidos y comprobantes anteriores siguen apuntando al producto
        Producto producto = obtenerProductoPorId(id);
        producto.setActivo(activo);
        auditoria.registrar(activo ? AccionAuditoria.PRODUCTO_RESTAURADO : AccionAuditoria.PRODUCTO_RETIRADO,
                producto.getNombre());
        return productoRepository.guardar(producto);
    }

    private Categoria resolverCategoria(Producto producto) {
        UUID categoriaId = producto.getCategoria().id();
        return categoriaRepository.buscarPorId(categoriaId)
                .orElseThrow(() -> new DomainException("CATEGORIA_NOT_FOUND",
                        "No se encontró la categoría con ID: " + categoriaId));
    }

    private void validarNombreLibre(String nombre, UUID propio) {
        productoRepository.buscarPorNombre(nombre)
                .filter(otro -> !otro.getId().equals(propio))
                .ifPresent(otro -> {
                    throw new DomainException("PRODUCTO_DUPLICADO", otro.getActivo()
                            ? "Ya existe el producto " + otro.getNombre()
                            : otro.getNombre() + " ya existe, pero está retirado. Devuélvelo a la carta");
                });
    }

    private static String describirCambio(Producto antes, String nombre, Producto cambios) {
        String detalle = antes.getNombre().equals(nombre) ? nombre : antes.getNombre() + " → " + nombre;
        return antes.getPrecio().compareTo(cambios.getPrecio()) == 0
                ? detalle
                : detalle + ": S/ " + antes.getPrecio() + " → S/ " + cambios.getPrecio();
    }
}
