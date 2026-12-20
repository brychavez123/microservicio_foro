package com.duoc.foro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import com.duoc.foro.Datos;
import com.duoc.foro.dto.ComentarioRequest;
import com.duoc.foro.dto.ComentarioResponse;
import com.duoc.foro.exception.AccesoDenegadoException;
import com.duoc.foro.exception.ConflictoException;
import com.duoc.foro.exception.RecursoNoEncontradoException;
import com.duoc.foro.model.Comentario;
import com.duoc.foro.model.EstadoPublicacion;
import com.duoc.foro.model.Tema;
import com.duoc.foro.model.Usuario;
import com.duoc.foro.repository.ComentarioRepository;
import com.duoc.foro.repository.UsuarioRepository;
import com.duoc.foro.security.UsuarioActual;

@ExtendWith(MockitoExtension.class)
class ComentarioServiceTest {

    @Mock
    private ComentarioRepository comentarioRepository;
    @Mock
    private TemaService temaService;
    @Mock
    private UsuarioRepository usuarioRepository;

    private ComentarioService service;

    private final Usuario ana = Datos.usuario(10L, "ana@foro.cl", "USUARIO");
    private final Authentication authAna = Datos.auth("ana@foro.cl", "USUARIO");
    private final Authentication authOtro = Datos.auth("otro@foro.cl", "USUARIO");
    private final Authentication authAdmin = Datos.auth("admin@foro.cl", "ADMIN");
    private final Authentication authModerador = Datos.auth("mod@foro.cl", "MODERADOR");
    private Tema tema;
    private Comentario activo;
    private Comentario baneado;

    @BeforeEach
    void setUp() {
        service = new ComentarioService(comentarioRepository, temaService, new UsuarioActual(usuarioRepository));
        tema = Datos.tema(1L, ana, Datos.categoria(1L, "Tecnología"), EstadoPublicacion.ACTIVO);
        activo = Datos.comentario(100L, tema, ana, EstadoPublicacion.ACTIVO);
        baneado = Datos.comentario(101L, tema, ana, EstadoPublicacion.BANEADO);
        lenient().when(comentarioRepository.findById(100L)).thenReturn(Optional.of(activo));
        lenient().when(comentarioRepository.findById(101L)).thenReturn(Optional.of(baneado));
    }

    @Test
    void listarPorTemaComoVisitanteSoloActivos() {
        when(comentarioRepository.findByTemaIdAndEstadoOrderByFechaAsc(1L, EstadoPublicacion.ACTIVO))
                .thenReturn(List.of(activo));
        List<ComentarioResponse> lista = service.listarPorTema(1L, null);
        assertThat(lista).extracting(ComentarioResponse::id).containsExactly(100L);
        assertThat(lista.get(0).autorRol()).isEqualTo("USUARIO");
        assertThat(lista.get(0).temaId()).isEqualTo(1L);
        verify(temaService).buscarVisible(1L, null);
    }

    @Test
    void listarPorTemaComoModeradorIncluyeBaneados() {
        when(comentarioRepository.findByTemaIdOrderByFechaAsc(1L)).thenReturn(List.of(activo, baneado));
        assertThat(service.listarPorTema(1L, authModerador)).hasSize(2);
    }

    @Test
    void comentarioDeAutorSinRolDevuelveRolNulo() {
        Comentario c = Datos.comentario(102L, tema, Datos.usuario(11L, "x@foro.cl", null), EstadoPublicacion.ACTIVO);
        when(comentarioRepository.findById(102L)).thenReturn(Optional.of(c));
        assertThat(service.obtener(102L, null).autorRol()).isNull();
    }

    @Test
    void obtenerComentarioActivo() {
        assertThat(service.obtener(100L, null).contenido()).isEqualTo("Comentario 100");
    }

    @Test
    void obtenerComentarioBaneadoSoloModeradores() {
        assertThat(service.obtener(101L, authAdmin).estado()).isEqualTo(EstadoPublicacion.BANEADO);
        assertThatThrownBy(() -> service.obtener(101L, authAna)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void obtenerInexistenteLanzaNoEncontrado() {
        when(comentarioRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener(9L, null)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void crearComentario() {
        when(temaService.buscarVisible(1L, authAna)).thenReturn(tema);
        when(usuarioRepository.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
        when(comentarioRepository.save(any(Comentario.class))).thenAnswer(inv -> {
            Comentario c = inv.getArgument(0);
            c.setId(200L);
            return c;
        });
        ComentarioResponse r = service.crear(1L, new ComentarioRequest("  Muy bueno  "), authAna);
        assertThat(r.id()).isEqualTo(200L);
        assertThat(r.contenido()).isEqualTo("Muy bueno");
        assertThat(r.autorId()).isEqualTo(10L);
    }

    @Test
    void comentarTemaBaneadoLanzaConflicto() {
        Tema temaBaneado = Datos.tema(2L, ana, tema.getCategoria(), EstadoPublicacion.BANEADO);
        when(temaService.buscarVisible(2L, authAdmin)).thenReturn(temaBaneado);
        ComentarioRequest req = new ComentarioRequest("Hola");
        assertThatThrownBy(() -> service.crear(2L, req, authAdmin)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void actualizarPorElAutor() {
        when(comentarioRepository.save(activo)).thenReturn(activo);
        assertThat(service.actualizar(100L, new ComentarioRequest(" Editado "), authAna).contenido())
                .isEqualTo("Editado");
    }

    @Test
    void actualizarPorOtroLanzaAccesoDenegado() {
        ComentarioRequest req = new ComentarioRequest("Editado");
        assertThatThrownBy(() -> service.actualizar(100L, req, authOtro)).isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void actualizarBaneadoSoloElAdmin() {
        ComentarioRequest req = new ComentarioRequest("Editado");
        assertThatThrownBy(() -> service.actualizar(101L, req, authAna)).isInstanceOf(ConflictoException.class);
        when(comentarioRepository.save(baneado)).thenReturn(baneado);
        assertThat(service.actualizar(101L, req, authAdmin).contenido()).isEqualTo("Editado");
    }

    @Test
    void eliminarPorElAutor() {
        service.eliminar(100L, authAna);
        verify(comentarioRepository).delete(activo);
    }

    @Test
    void eliminarPorOtroLanzaAccesoDenegado() {
        assertThatThrownBy(() -> service.eliminar(100L, authOtro)).isInstanceOf(AccesoDenegadoException.class);
        verify(comentarioRepository, never()).delete(any());
    }
}
