package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.model.AccionAuditoria;
import com.facturation.restaurant.domain.model.Rol;
import com.facturation.restaurant.domain.model.Usuario;
import com.facturation.restaurant.domain.port.out.AuditoriaPort;
import com.facturation.restaurant.domain.port.out.CodificadorPasswordPort;
import com.facturation.restaurant.domain.port.out.UsuarioActualPort;
import com.facturation.restaurant.domain.port.out.UsuarioRepositoryPort;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GestionUsuarioServiceTest {

    private static final UUID ID = UUID.randomUUID();

    @Mock
    private UsuarioRepositoryPort usuarioRepository;
    @Mock
    private CodificadorPasswordPort codificadorPassword;
    @Mock
    private UsuarioActualPort usuarioActual;
    @Mock
    private AuditoriaPort auditoria;
    @InjectMocks
    private GestionUsuarioService service;

    @Test
    void deberia_crear_el_usuario_activo_y_en_minusculas_sin_auditar_la_password() {
        when(codificadorPassword.codificar("clave-segura")).thenReturn("hash");
        when(usuarioRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        Usuario creado = service.crearUsuario(" Ana.Q ", "clave-segura", "Ana Quispe", Rol.MOZO);

        assertThat(creado.getUsername()).isEqualTo("ana.q");
        assertThat(creado.getPasswordHash()).isEqualTo("hash");
        assertThat(creado.getActivo()).isTrue();
        verify(auditoria).registrar(AccionAuditoria.USUARIO_CREADO, "ana.q como MOZO");
    }

    @Test
    void deberia_rechazar_el_usuario_cuando_ya_existe() {
        when(usuarioRepository.buscarPorUsername("ana")).thenReturn(Optional.of(usuario(Rol.MOZO)));

        assertRechazo("USUARIO_DUPLICADO", () -> service.crearUsuario("Ana", "clave-segura", "Ana", Rol.MOZO));
    }

    @Test
    void deberia_impedir_que_un_administrador_se_quite_el_acceso() {
        when(usuarioRepository.buscarPorId(ID)).thenReturn(Optional.of(usuario(Rol.ADMIN)));
        when(usuarioActual.username()).thenReturn("ana");

        assertRechazo("USUARIO_PROPIO", () -> service.cambiarActivo(ID, false));
        assertRechazo("USUARIO_PROPIO", () -> service.actualizarUsuario(ID, "Ana", Rol.MOZO));
    }

    @Test
    void deberia_cambiar_el_rol_de_otro_usuario() {
        when(usuarioRepository.buscarPorId(ID)).thenReturn(Optional.of(usuario(Rol.MOZO)));
        when(usuarioActual.username()).thenReturn("admin");
        when(usuarioRepository.guardar(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.actualizarUsuario(ID, "Ana", Rol.CAJERO).getRol()).isEqualTo(Rol.CAJERO);
        verify(auditoria).registrar(AccionAuditoria.USUARIO_ACTUALIZADO, "ana: MOZO → CAJERO");
    }

    private static Usuario usuario(Rol rol) {
        return new Usuario(ID, "ana", "hash", "Ana", rol, true);
    }

    private void assertRechazo(String codigo, ThrowingCallable accion) {
        assertThatThrownBy(accion).extracting("codigo").isEqualTo(codigo);
        verify(usuarioRepository, never()).guardar(any());
    }
}
