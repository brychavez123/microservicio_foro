package com.duoc.foro.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.duoc.foro.Datos;
import com.duoc.foro.dto.CategoriaRequest;
import com.duoc.foro.dto.CategoriaResponse;
import com.duoc.foro.dto.CategoriaResumenResponse;
import com.duoc.foro.exception.ConflictoException;
import com.duoc.foro.exception.RecursoNoEncontradoException;
import com.duoc.foro.model.Categoria;
import com.duoc.foro.model.EstadoPublicacion;
import com.duoc.foro.repository.CategoriaRepository;
import com.duoc.foro.repository.TemaRepository;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;
    @Mock
    private TemaRepository temaRepository;
    @InjectMocks
    private CategoriaService service;

    private final Categoria tecnologia = Datos.categoria(1L, "Tecnología");

    @Test
    void listarYObtener() {
        when(categoriaRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(tecnologia));
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(tecnologia));
        assertThat(service.listar()).extracting(CategoriaResponse::nombre).containsExactly("Tecnología");
        assertThat(service.obtener(1L).icono()).isEqualTo("bi-cpu");
    }

    @Test
    void obtenerInexistenteLanzaNoEncontrado() {
        when(categoriaRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.obtener(9L)).isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void resumenCuentaSoloTemasActivos() {
        List<CategoriaResumenResponse> resumen = List.of(new CategoriaResumenResponse(1L, "Tecnología", 3L));
        when(categoriaRepository.resumenTemasPorCategoria(EstadoPublicacion.ACTIVO)).thenReturn(resumen);
        assertThat(service.resumen()).isEqualTo(resumen);
    }

    @Test
    void crearConValoresPorDefecto() {
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));
        CategoriaResponse r = service.crear(new CategoriaRequest(" Música ", "Bandas", null, null));
        assertThat(r.nombre()).isEqualTo("Música");
        assertThat(r.icono()).isEqualTo(CategoriaService.ICONO_POR_DEFECTO);
        assertThat(r.color()).isEqualTo(CategoriaService.COLOR_POR_DEFECTO);
    }

    @Test
    void crearConIconoYColor() {
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));
        CategoriaResponse r = service.crear(new CategoriaRequest("Cine", null, "bi-film", "#FF0000"));
        assertThat(r.icono()).isEqualTo("bi-film");
        assertThat(r.color()).isEqualTo("#FF0000");
    }

    @Test
    void crearRepetidaLanzaConflicto() {
        when(categoriaRepository.existsByNombreIgnoreCase("Tecnología")).thenReturn(true);
        CategoriaRequest req = new CategoriaRequest("Tecnología", null, null, null);
        assertThatThrownBy(() -> service.crear(req)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void actualizarConMismoNombreNoRevisaDuplicados() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(tecnologia));
        when(categoriaRepository.save(tecnologia)).thenReturn(tecnologia);
        CategoriaResponse r = service.actualizar(1L, new CategoriaRequest("tecnología", "Nueva", null, null));
        assertThat(r.descripcion()).isEqualTo("Nueva");
        assertThat(r.icono()).isEqualTo(CategoriaService.ICONO_POR_DEFECTO);
        verify(categoriaRepository, never()).existsByNombreIgnoreCase(any());
    }

    @Test
    void actualizarConNombreNuevoLibre() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(tecnologia));
        when(categoriaRepository.existsByNombreIgnoreCase("Ciencia")).thenReturn(false);
        when(categoriaRepository.save(tecnologia)).thenReturn(tecnologia);
        CategoriaResponse r = service.actualizar(1L, new CategoriaRequest("Ciencia", null, "bi-flask", "#000000"));
        assertThat(r.nombre()).isEqualTo("Ciencia");
        assertThat(r.color()).isEqualTo("#000000");
    }

    @Test
    void actualizarConNombreDeOtraCategoriaLanzaConflicto() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(tecnologia));
        when(categoriaRepository.existsByNombreIgnoreCase("Deportes")).thenReturn(true);
        CategoriaRequest req = new CategoriaRequest("Deportes", null, null, null);
        assertThatThrownBy(() -> service.actualizar(1L, req)).isInstanceOf(ConflictoException.class);
    }

    @Test
    void eliminarSinTemas() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(tecnologia));
        when(temaRepository.existsByCategoriaId(1L)).thenReturn(false);
        service.eliminar(1L);
        verify(categoriaRepository).delete(tecnologia);
    }

    @Test
    void eliminarConTemasLanzaConflicto() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(tecnologia));
        when(temaRepository.existsByCategoriaId(1L)).thenReturn(true);
        assertThatThrownBy(() -> service.eliminar(1L)).isInstanceOf(ConflictoException.class)
                .hasMessageContaining("Tecnología");
        verify(categoriaRepository, never()).delete(any());
    }
}
