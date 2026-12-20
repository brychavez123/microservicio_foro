package com.duoc.foro.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import com.duoc.foro.Datos;
import com.duoc.foro.repository.UsuarioRepository;

class UsuarioDetailsServiceTest {

    private final UsuarioRepository repo = mock(UsuarioRepository.class);
    private final UsuarioDetailsService service = new UsuarioDetailsService(repo);

    @Test
    void cargaElUsuarioConSuRol() {
        when(repo.findByEmailIgnoreCase("mod@foro.cl")).thenReturn(Optional.of(Datos.usuario(2L, "mod@foro.cl", "moderador")));
        UserDetails d = service.loadUserByUsername("mod@foro.cl");
        assertThat(d.getUsername()).isEqualTo("mod@foro.cl");
        assertThat(d.getAuthorities()).extracting("authority").containsExactly("ROLE_MODERADOR");
    }

    @Test
    void usuarioInexistenteLanzaExcepcion() {
        when(repo.findByEmailIgnoreCase("no@foro.cl")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.loadUserByUsername("no@foro.cl")).isInstanceOf(UsernameNotFoundException.class);
    }
}
