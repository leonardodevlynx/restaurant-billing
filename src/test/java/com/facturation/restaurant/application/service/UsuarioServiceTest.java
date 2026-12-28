package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.CredencialesInvalidasException;
import com.facturation.restaurant.domain.exception.DemasiadosIntentosException;
import com.facturation.restaurant.domain.model.Rol;
import com.facturation.restaurant.domain.model.Sesion;
import com.facturation.restaurant.domain.model.TokenAcceso;
import com.facturation.restaurant.domain.model.Usuario;
import com.facturation.restaurant.domain.port.out.CodificadorPasswordPort;
import com.facturation.restaurant.domain.port.out.ControlIntentosLoginPort;
import com.facturation.restaurant.domain.port.out.GeneradorTokenPort;
import com.facturation.restaurant.domain.port.out.UsuarioRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepositoryPort usuarioRepository;
    @Mock
    private CodificadorPasswordPort codificadorPassword;
    @Mock
    private GeneradorTokenPort generadorToken;
    @Mock
    private ControlIntentosLoginPort controlIntentos;

    private UsuarioService service;

    @BeforeEach
    void crearServicio() {
        when(codificadorPassword.codificar(anyString())).thenReturn("hash-ficticio");
        service = new UsuarioService(usuarioRepository, codificadorPassword, generadorToken, controlIntentos);
    }

    @Test
    void deberia_abrir_sesion_cuando_las_credenciales_son_correctas() {
        Usuario usuario = usuario(true);
        TokenAcceso token = new TokenAcceso("jwt", Instant.now());
        when(usuarioRepository.buscarPorUsername("ana")).thenReturn(Optional.of(usuario));
        when(codificadorPassword.coincide("clave", "hash")).thenReturn(true);
        when(generadorToken.generar(usuario)).thenReturn(token);

        assertThat(service.autenticar(" Ana ", "clave")).isEqualTo(new Sesion(token, usuario));
        verify(controlIntentos).reiniciar("ana");
    }

    @Test
    void deberia_rechazar_cuando_la_password_no_coincide() {
        when(usuarioRepository.buscarPorUsername("ana")).thenReturn(Optional.of(usuario(true)));
        when(codificadorPassword.coincide("mala", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.autenticar("ana", "mala"))
                .isInstanceOf(CredencialesInvalidasException.class);
        verify(controlIntentos).registrarFallo("ana");
        verifyNoInteractions(generadorToken);
    }

    @Test
    void deberia_rechazar_cuando_el_usuario_esta_inactivo() {
        when(usuarioRepository.buscarPorUsername("ana")).thenReturn(Optional.of(usuario(false)));
        when(codificadorPassword.coincide("clave", "hash")).thenReturn(true);

        assertThatThrownBy(() -> service.autenticar("ana", "clave"))
                .isInstanceOf(CredencialesInvalidasException.class);
        verifyNoInteractions(generadorToken);
    }

    @Test
    void deberia_comparar_un_hash_igualmente_cuando_el_usuario_no_existe() {
        when(usuarioRepository.buscarPorUsername("nadie")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.autenticar("nadie", "clave"))
                .isInstanceOf(CredencialesInvalidasException.class);
        verify(codificadorPassword).coincide("clave", "hash-ficticio");
        verify(controlIntentos).registrarFallo("nadie");
    }

    @Test
    void deberia_guardar_la_password_codificada_cuando_registra_un_usuario() {
        when(usuarioRepository.buscarPorUsername("luz")).thenReturn(Optional.empty());
        when(codificadorPassword.codificar("clave")).thenReturn("hash-luz");

        assertThat(service.registrarSiNoExiste("luz", "clave", "Luz", Rol.CAJERO)).isTrue();

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).guardar(guardado.capture());
        assertThat(guardado.getValue().getPasswordHash()).isEqualTo("hash-luz");
        assertThat(guardado.getValue().getRol()).isEqualTo(Rol.CAJERO);
        assertThat(guardado.getValue().getActivo()).isTrue();
    }

    @Test
    void no_deberia_modificar_al_usuario_cuando_ya_existe() {
        when(usuarioRepository.buscarPorUsername("ana")).thenReturn(Optional.of(usuario(true)));

        assertThat(service.registrarSiNoExiste("ana", "otra", "Ana", Rol.CAJERO)).isFalse();
        verify(usuarioRepository, never()).guardar(any());
    }

    @Test
    void deberia_rechazar_sin_comprobar_la_password_cuando_el_usuario_esta_bloqueado() {
        when(controlIntentos.estaBloqueado("ana")).thenReturn(true);

        assertThatThrownBy(() -> service.autenticar("ana", "clave"))
                .isInstanceOf(DemasiadosIntentosException.class);
        verifyNoInteractions(usuarioRepository);
    }

    @ParameterizedTest
    @CsvSource({"true,MOZO,true", "true,CAJERO,false", "false,MOZO,false"})
    void deberia_validar_la_sesion_segun_el_estado_y_rol_actuales(boolean activo, String rol, boolean vigente) {
        when(usuarioRepository.buscarPorUsername("ana")).thenReturn(Optional.of(usuario(activo)));

        assertThat(service.sesionVigente("ana", rol)).isEqualTo(vigente);
    }

    private static Usuario usuario(boolean activo) {
        return new Usuario(UUID.randomUUID(), "ana", "hash", "Ana", Rol.MOZO, activo);
    }
}
