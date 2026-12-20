package com.duoc.foro;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import com.duoc.foro.model.Categoria;
import com.duoc.foro.model.Comentario;
import com.duoc.foro.model.EstadoPublicacion;
import com.duoc.foro.model.Rol;
import com.duoc.foro.model.Tema;
import com.duoc.foro.model.Usuario;

/** Datos de prueba compartidos. Usuario y Rol son de solo lectura, por eso se llenan por reflexión. */
public final class Datos {

    private Datos() {
    }

    public static Rol rol(Long id, String nombre) {
        Rol rol = new Rol();
        ReflectionTestUtils.setField(rol, "id", id);
        ReflectionTestUtils.setField(rol, "nombre", nombre);
        return rol;
    }

    public static Usuario usuario(Long id, String email, String rol) {
        Usuario u = new Usuario();
        ReflectionTestUtils.setField(u, "id", id);
        ReflectionTestUtils.setField(u, "nombre", "Usuario " + id);
        ReflectionTestUtils.setField(u, "email", email);
        ReflectionTestUtils.setField(u, "password", "hash");
        ReflectionTestUtils.setField(u, "rol", rol == null ? null : rol(1L, rol));
        ReflectionTestUtils.setField(u, "fechaRegistro", LocalDate.of(2026, 1, 1));
        ReflectionTestUtils.setField(u, "bio", "bio");
        ReflectionTestUtils.setField(u, "color", "#5B4BDB");
        return u;
    }

    public static Categoria categoria(Long id, String nombre) {
        Categoria c = new Categoria();
        c.setId(id);
        c.setNombre(nombre);
        c.setDescripcion("Descripción de " + nombre);
        c.setIcono("bi-cpu");
        c.setColor("#123456");
        return c;
    }

    public static Tema tema(Long id, Usuario autor, Categoria categoria, EstadoPublicacion estado) {
        Tema t = new Tema();
        t.setId(id);
        t.setTitulo("Tema " + id);
        t.setContenido("Contenido del tema " + id);
        t.setFechaCreacion(LocalDateTime.of(2026, 12, 1, 10, 0));
        t.setEstado(estado);
        t.setUsuario(autor);
        t.setCategoria(categoria);
        return t;
    }

    public static Comentario comentario(Long id, Tema tema, Usuario autor, EstadoPublicacion estado) {
        Comentario c = new Comentario();
        c.setId(id);
        c.setContenido("Comentario " + id);
        c.setFecha(LocalDateTime.of(2026, 12, 2, 10, 0));
        c.setEstado(estado);
        c.setTema(tema);
        c.setUsuario(autor);
        return c;
    }

    public static Authentication auth(String email, String rol) {
        return new UsernamePasswordAuthenticationToken(email, "x", List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
    }
}
