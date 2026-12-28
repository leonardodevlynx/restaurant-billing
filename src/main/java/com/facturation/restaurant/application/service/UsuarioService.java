package com.facturation.restaurant.application.service;

import com.facturation.restaurant.domain.exception.CredencialesInvalidasException;
import com.facturation.restaurant.domain.model.Rol;
import com.facturation.restaurant.domain.model.Sesion;
import com.facturation.restaurant.domain.model.Usuario;
import com.facturation.restaurant.domain.port.in.AutenticarUsuarioUseCase;
import com.facturation.restaurant.domain.port.in.RegistrarUsuarioUseCase;
import com.facturation.restaurant.domain.port.out.CodificadorPasswordPort;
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
    private final String hashFicticio;

    public UsuarioService(UsuarioRepositoryPort usuarioRepository,
                          CodificadorPasswordPort codificadorPassword,
                          GeneradorTokenPort generadorToken) {
        this.usuarioRepository = usuarioRepository;
        this.codificadorPassword = codificadorPassword;
        this.generadorToken = generadorToken;
        this.hashFicticio = codificadorPassword.codificar(UUID.randomUUID().toString());
    }

    @Override
    public Sesion autenticar(String username, String password) {
        Optional<Usuario> encontrado = usuarioRepository.buscarPorUsername(username);

        // Siempre se compara un hash: así el tiempo de respuesta no revela qué usuarios existen
        String hash = encontrado.map(Usuario::getPasswordHash).orElse(hashFicticio);
        boolean passwordCorrecta = codificadorPassword.coincide(password, hash);

        Usuario usuario = encontrado
                .filter(candidato -> passwordCorrecta && candidato.getActivo())
                .orElseThrow(CredencialesInvalidasException::new);

        return new Sesion(generadorToken.generar(usuario), usuario);
    }

    @Override
    public boolean registrarSiNoExiste(String username, String password, String nombre, Rol rol) {
        if (usuarioRepository.buscarPorUsername(username).isPresent()) {
            return false;
        }
        usuarioRepository.guardar(new Usuario(
                null, username, codificadorPassword.codificar(password), nombre, rol, true));
        return true;
    }
}
