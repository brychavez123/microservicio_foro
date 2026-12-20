package com.duoc.foro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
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
import com.duoc.foro.dto.EstadisticasResponse;
import com.duoc.foro.dto.TemaRequest;
import com.duoc.foro.dto.TemaResponse;
import com.duoc.foro.exception.AccesoDenegadoException;
import com.duoc.foro.exception.ConflictoException;
import com.duoc.foro.exception.RecursoNoEncontradoException;
import com.duoc.foro.model.Categoria;
import com.duoc.foro.model.EstadoPublicacion;
import com.duoc.foro.model.Tema;
import com.duoc.foro.model.Usuario;
import com.duoc.foro.repository.ComentarioRepository;
import com.duoc.foro.repository.TemaRepository;
import com.duoc.foro.repository.UsuarioRepository;
import com.duoc.foro.security.UsuarioActual;

@ExtendWith(MockitoExtension.class)
class TemaServiceTest {

    @Mock
    private TemaRepository temaRepository;
    @Mock
    private ComentarioRepository comentarioRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private CategoriaService categoriaService;

    private TemaService service;

    private final Usuario ana = Datos.usuario(10L, "ana@foro.cl", "USUARIO");
    private final Categoria tecnologia = Datos.categoria(1L, "Tecnología");
    private final Authentication authAna = Datos.auth("ana@foro.cl", "USUARIO");
    private final Authentication authOtro = Datos.auth("otro@foro.cl", "USUARIO");
    private final Authentication authAdmin = Datos.auth("admin@foro.cl", "ADMIN");
    private final Authentication authModerador = Datos.auth("mod@foro.cl", "MODERADOR");
    private Tema activo;
    private Tema baneado;

    @BeforeEach
    void setUp() {
        // UsuarioActual es real: así también se prueba su lógica de roles
        service = new TemaService(temaRepository, comentarioRepository, usuarioRepository, categoriaService,
                new UsuarioActual(usuarioRepository));
        activo = Datos.tema(1L, ana, tecnologia, EstadoPublicacion.ACTIVO);
        baneado = Datos.tema(2L, ana, tecnologia, EstadoPublicacion.BANEADO);
        baneado.setMotivoBaneo("Spam");
        lenient().when(comentarioRepository.countByTemaIdAndEstado(anyLong(), eq(EstadoPublicacion.ACTIVO)))
                .thenReturn(4L);
        lenient().when(temaRepository.findById(1L)).thenReturn(Optional.of(activo));
        lenient().when(temaRepository.findById(2L)).thenReturn(Optional.of(baneado));
    }

    // ---------- lectura ----------

    @Test
    void listarDevuelveTemasActivosConTotalDeComentarios() {
        when(temaRepository.findByEstadoOrderByFechaCreacionDesc(EstadoPublicacion.ACTIVO)).thenReturn(List.of(activo));
        List<TemaResponse> lista = service.listar();
        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).totalComentarios()).isEqualTo(4L);
        assertThat(lista.get(0).categoria()).isEqualTo("Tecnología");
        assertThat(lista.get(0).autorId()).isEqualTo(10L);
    }

    @Test
    void obtenerTemaActivoEsPublico() {
        assertThat(service.obtener(1L, null).titulo()).isEqualTo("Tema 1");
    }

    @Test
    void obtenerTemaBaneadoSoloParaModeradores() {
        assertThat(service.obtener(2L, authModerador).motivoBaneo()).isEqualTo("Spam");
        assertThat(service.obtener(2L, authAdmin).estado()).isEqualTo(EstadoPublicacion.BANEADO);
        assertThatThrownBy(() -> service.obtener(2L, authAna)).isInstanceOf(RecursoNoEncontradoException.class);
        assertThatThrownBy(() -> service.obtener(2L, null)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void obtenerInexistenteLanzaNoEncontrado() {
        when(temaRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener(99L, null)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void listarPorCategoria() {
        when(temaRepository.findByCategoriaIdAndEstadoOrderByFechaCreacionDesc(1L, EstadoPublicacion.ACTIVO))
                .thenReturn(List.of(activo));
        assertThat(service.listarPorCategoria(1L)).hasSize(1);
        verify(categoriaService).buscarPorId(1L);
    }

    @Test
    void listarPorUsuarioExistente() {
        when(usuarioRepository.existsById(10L)).thenReturn(true);
        when(temaRepository.findByUsuarioIdAndEstadoOrderByFechaCreacionDesc(10L, EstadoPublicacion.ACTIVO))
                .thenReturn(List.of(activo));
        assertThat(service.listarPorUsuario(10L)).hasSize(1);
    }

    @Test
    void listarPorUsuarioInexistenteLanzaNoEncontrado() {
        when(usuarioRepository.existsById(77L)).thenReturn(false);
        assertThatThrownBy(() -> service.listarPorUsuario(77L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void buscarConTexto() {
        when(temaRepository.buscarPorTexto("angular", EstadoPublicacion.ACTIVO)).thenReturn(List.of(activo));
        assertThat(service.buscar("  angular ")).hasSize(1);
    }

    @Test
    void buscarSinTextoDevuelveTodos() {
        when(temaRepository.findByEstadoOrderByFechaCreacionDesc(EstadoPublicacion.ACTIVO)).thenReturn(List.of(activo));
        assertThat(service.buscar(null)).hasSize(1);
        assertThat(service.buscar("   ")).hasSize(1);
    }

    @Test
    void estadisticas() {
        when(temaRepository.countByEstado(EstadoPublicacion.ACTIVO)).thenReturn(5L);
        when(comentarioRepository.countByEstado(EstadoPublicacion.ACTIVO)).thenReturn(12L);
        when(usuarioRepository.count()).thenReturn(3L);
        assertThat(service.estadisticas()).isEqualTo(new EstadisticasResponse(5L, 12L, 3L));
    }

    // ---------- escritura ----------

    @Test
    void crearAsignaAutorYCategoria() {
        when(categoriaService.buscarPorId(1L)).thenReturn(tecnologia);
        when(usuarioRepository.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
        when(temaRepository.save(any(Tema.class))).thenAnswer(inv -> {
            Tema t = inv.getArgument(0);
            t.setId(5L);
            return t;
        });
        TemaResponse r = service.crear(new TemaRequest("  Mi tema  ", "  Contenido largo  ", 1L), authAna);
        assertThat(r.id()).isEqualTo(5L);
        assertThat(r.titulo()).isEqualTo("Mi tema");
        assertThat(r.contenido()).isEqualTo("Contenido largo");
        assertThat(r.autor()).isEqualTo("Usuario 10");
    }

    @Test
    void crearConUsuarioAutenticadoInexistenteLanzaNoEncontrado() {
        when(categoriaService.buscarPorId(1L)).thenReturn(tecnologia);
        when(usuarioRepository.findByEmailIgnoreCase("otro@foro.cl")).thenReturn(Optional.empty());
        TemaRequest req = new TemaRequest("Mi tema", "Contenido largo", 1L);
        assertThatThrownBy(() -> service.crear(req, authOtro)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void actualizarPorElAutor() {
        Categoria otra = Datos.categoria(2L, "Ciencia");
        when(categoriaService.buscarPorId(2L)).thenReturn(otra);
        when(temaRepository.save(activo)).thenReturn(activo);
        TemaResponse r = service.actualizar(1L, new TemaRequest("Nuevo título", "Nuevo contenido", 2L), authAna);
        assertThat(r.titulo()).isEqualTo("Nuevo título");
        assertThat(r.categoria()).isEqualTo("Ciencia");
    }

    @Test
    void actualizarPorOtroUsuarioLanzaAccesoDenegado() {
        TemaRequest req = new TemaRequest("Nuevo título", "Nuevo contenido", 1L);
        assertThatThrownBy(() -> service.actualizar(1L, req, authOtro)).isInstanceOf(AccesoDenegadoException.class);
        assertThatThrownBy(() -> service.actualizar(1L, req, null)).isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void actualizarTemaBaneadoSoloLoHaceElAdmin() {
        TemaRequest req = new TemaRequest("Nuevo título", "Nuevo contenido", 1L);
        assertThatThrownBy(() -> service.actualizar(2L, req, authAna)).isInstanceOf(ConflictoException.class);

        when(categoriaService.buscarPorId(1L)).thenReturn(tecnologia);
        when(temaRepository.save(baneado)).thenReturn(baneado);
        assertThat(service.actualizar(2L, req, authAdmin).titulo()).isEqualTo("Nuevo título");
    }

    @Test
    void eliminarBorraTambienLosComentarios() {
        service.eliminar(1L, authAdmin);
        verify(comentarioRepository).deleteByTemaId(1L);
        verify(temaRepository).delete(activo);
    }

    @Test
    void eliminarPorOtroUsuarioLanzaAccesoDenegado() {
        assertThatThrownBy(() -> service.eliminar(1L, authOtro)).isInstanceOf(AccesoDenegadoException.class);
    }

    @Test
    void registrarVistaSumaUno() {
        when(temaRepository.save(activo)).thenReturn(activo);
        assertThat(service.registrarVista(1L, null).vistas()).isEqualTo(1L);
        assertThat(service.registrarVista(1L, null).vistas()).isEqualTo(2L);
    }

    @Test
    void alternarLikeMarcaYDesmarca() {
        when(usuarioRepository.findByEmailIgnoreCase("ana@foro.cl")).thenReturn(Optional.of(ana));
        when(temaRepository.save(activo)).thenReturn(activo);
        assertThat(service.alternarLike(1L, authAna).likes()).containsExactly(10L);
        assertThat(service.alternarLike(1L, authAna).likes()).isEmpty();
    }

    @Test
    void likeEnTemaBaneadoLanzaConflicto() {
        assertThatThrownBy(() -> service.alternarLike(2L, authAdmin)).isInstanceOf(ConflictoException.class);
    }
}
