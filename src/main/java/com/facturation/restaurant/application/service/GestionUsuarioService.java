package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.DomainException;
import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.Rol;
import com.facturation.restaurant.domain.model.Usuario;
import com.facturation.restaurant.domain.port.in.GestionUsuarioUseCase;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.CodificadorPasswordPort;
import com.facturation.restaurant.domain.port.out.UsuarioActualPort;
import com.facturation.restaurant.domain.port.out.UsuarioRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class GestionUsuarioService implements GestionUsuarioUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final CodificadorPasswordPort codificadorPassword;
    private final UsuarioActualPort usuarioActual;
    private final AuditoriaPort auditoria;

    public GestionUsuarioService(UsuarioRepositoryPort usuarioRepository,
                                 CodificadorPasswordPort codificadorPassword,
                                 UsuarioActualPort usuarioActual,
                                 AuditoriaPort auditoria) {
        this.usuarioRepository = usuarioRepository;
        this.codificadorPassword = codificadorPassword;
        this.usuarioActual = usuarioActual;
        this.auditoria = auditoria;
    }

    @Override
    public List<Usuario> listarUsuarios() {
        return usuarioRepository.buscarTodos();
    }

    @Override
    public Usuario crearUsuario(String username, String password, String nombre, Rol rol) {
        String normalizado = Usuario.normalizarUsername(username);
        if (usuarioRepository.buscarPorUsername(normalizado).isPresent()) {
            throw new DomainException("USUARIO_DUPLICADO", "Ya existe el usuario " + normalizado);
        }
        Usuario creado = usuarioRepository.guardar(new Usuario(
                null, normalizado, codificadorPassword.codificar(password), nombre.trim(), rol, true));
        auditoria.registrar(AccionAuditoria.USUARIO_CREADO, normalizado + " como " + rol);
        return creado;
    }

    @Override
    public Usuario actualizarUsuario(UUID id, String nombre, Rol rol) {
        Usuario usuario = buscar(id);
        if (usuario.getRol() != rol) {
            impedirSobreUnoMismo(usuario, "No puedes cambiar tu propio rol");
        }
        String detalle = usuario.getRol() == rol
                ? usuario.getUsername()
                : usuario.getUsername() + ": " + usuario.getRol() + " → " + rol;

        usuario.setNombre(nombre.trim());
        usuario.setRol(rol);
        auditoria.registrar(AccionAuditoria.USUARIO_ACTUALIZADO, detalle);
        return usuarioRepository.guardar(usuario);
    }

    @Override
    public Usuario cambiarActivo(UUID id, boolean activo) {
        Usuario usuario = buscar(id);
        if (!activo) {
            impedirSobreUnoMismo(usuario, "No puedes desactivar tu propio usuario");
        }
        usuario.setActivo(activo);
        auditoria.registrar(activo ? AccionAuditoria.USUARIO_ACTIVADO : AccionAuditoria.USUARIO_DESACTIVADO,
                usuario.getUsername());
        return usuarioRepository.guardar(usuario);
    }

    @Override
    public void cambiarPassword(UUID id, String password) {
        Usuario usuario = buscar(id);
        usuario.setPasswordHash(codificadorPassword.codificar(password));
        usuarioRepository.guardar(usuario);
        auditoria.registrar(AccionAuditoria.PASSWORD_CAMBIADA, usuario.getUsername());
    }

    private Usuario buscar(UUID id) {
        return usuarioRepository.buscarPorId(id)
                .orElseThrow(() -> new DomainException("USUARIO_NOT_FOUND",
                        "No se encontró el usuario con ID: " + id));
    }

    // Así siempre queda al menos un administrador activo: el que está haciendo el cambio
    private void impedirSobreUnoMismo(Usuario usuario, String mensaje) {
        if (usuario.getUsername().equals(usuarioActual.username())) {
            throw new DomainException("USUARIO_PROPIO", mensaje);
        }
    }
}
