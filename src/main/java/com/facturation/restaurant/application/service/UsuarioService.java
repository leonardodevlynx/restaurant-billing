package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.CredencialesInvalidasException;
import com.facturation.restaurant.domain.exception.DemasiadosIntentosException;
import com.facturation.restaurant.domain.model.Rol;
import com.facturation.restaurant.domain.model.Sesion;
import com.facturation.restaurant.domain.model.Usuario;
import com.facturation.restaurant.domain.port.in.AutenticarUsuarioUseCase;
import com.facturation.restaurant.domain.port.in.RegistrarUsuarioUseCase;
import com.facturation.restaurant.domain.port.out.CodificadorPasswordPort;
import com.facturation.restaurant.domain.port.out.ControlIntentosLoginPort;
import com.facturation.restaurant.domain.port.out.GeneradorTokenPort;
import com.facturation.restaurant.domain.port.out.UsuarioRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class UsuarioService implements AutenticarUsuarioUseCase, RegistrarUsuarioUseCase {

    private final UsuarioRepositoryPort usuarioRepository;
    private final CodificadorPasswordPort codificadorPassword;
    private final GeneradorTokenPort generadorToken;
    private final ControlIntentosLoginPort controlIntentos;
    private final String hashFicticio;

    public UsuarioService(UsuarioRepositoryPort usuarioRepository,
                          CodificadorPasswordPort codificadorPassword,
                          GeneradorTokenPort generadorToken,
                          ControlIntentosLoginPort controlIntentos) {
        this.usuarioRepository = usuarioRepository;
        this.codificadorPassword = codificadorPassword;
        this.generadorToken = generadorToken;
        this.controlIntentos = controlIntentos;
        this.hashFicticio = codificadorPassword.codificar(UUID.randomUUID().toString());
    }

    @Override
    public Sesion autenticar(String username, String password) {
        String normalizado = Usuario.normalizarUsername(username);
        // Se cuenta también a los usuarios inexistentes: así el bloqueo no revela cuáles existen
        if (controlIntentos.estaBloqueado(normalizado)) {
            throw new DemasiadosIntentosException();
        }
        Optional<Usuario> encontrado = usuarioRepository.buscarPorUsername(normalizado);

        // Siempre se compara un hash: así el tiempo de respuesta no revela qué usuarios existen
        String hash = encontrado.map(Usuario::getPasswordHash).orElse(hashFicticio);
        boolean passwordCorrecta = codificadorPassword.coincide(password, hash);

        Usuario usuario = encontrado
                .filter(candidato -> passwordCorrecta && candidato.getActivo())
                .orElseThrow(() -> {
                    controlIntentos.registrarFallo(normalizado);
                    return new CredencialesInvalidasException();
                });
        controlIntentos.reiniciar(normalizado);
        return new Sesion(generadorToken.generar(usuario), usuario);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean sesionVigente(String username, String rol) {
        return usuarioRepository.buscarPorUsername(username)
                .filter(Usuario::getActivo)
                .filter(usuario -> usuario.getRol().name().equals(rol))
                .isPresent();
    }

    @Override
    public boolean registrarSiNoExiste(String username, String password, String nombre, Rol rol) {
        String normalizado = Usuario.normalizarUsername(username);
        if (usuarioRepository.buscarPorUsername(normalizado).isPresent()) {
            return false;
        }
        usuarioRepository.guardar(new Usuario(
                null, normalizado, codificadorPassword.codificar(password), nombre, rol, true));
        return true;
    }
}
