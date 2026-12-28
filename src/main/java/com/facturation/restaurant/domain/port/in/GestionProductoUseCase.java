package com.facturation.restaurant.domain.port.in;

import com.facturation.restaurant.domain.model.Producto;
import java.util.List;
import java.util.UUID;

public interface GestionProductoUseCase {
    Producto crearProducto(Producto producto);
    Producto obtenerProductoPorId(UUID id);
    /** Productos de la carta, incluidos los agotados; no incluye los retirados. */
    List<Producto> listarProductos();
    List<Producto> listarTodos();
    List<Producto> listarProductosDisponibles();
    Producto actualizarProducto(UUID id, Producto producto);
    Producto cambiarDisponible(UUID id, boolean disponible);
    Producto cambiarActivo(UUID id, boolean activo);
}