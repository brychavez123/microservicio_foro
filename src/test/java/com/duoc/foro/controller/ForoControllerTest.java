package com.duoc.foro.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.duoc.foro.dto.CategoriaResponse;
import com.duoc.foro.dto.CategoriaResumenResponse;
import com.duoc.foro.dto.ComentarioResponse;
import com.duoc.foro.dto.EstadisticasResponse;
import com.duoc.foro.dto.TemaResponse;
import com.duoc.foro.exception.AccesoDenegadoException;
import com.duoc.foro.exception.ConflictoException;
import com.duoc.foro.exception.RecursoNoEncontradoException;
import com.duoc.foro.model.EstadoPublicacion;
import com.duoc.foro.security.SecurityConfig;
import com.duoc.foro.service.CategoriaService;
import com.duoc.foro.service.ComentarioService;
import com.duoc.foro.service.TemaService;

@WebMvcTest(controllers = { CategoriaController.class, ComentarioController.class, EstadisticasController.class,
        InfoController.class, TemaController.class })
@Import(SecurityConfig.class)
class ForoControllerTest {

    private static final String TEMA = """
            {"titulo":"Mi primer tema","contenido":"Contenido suficientemente largo","categoriaId":1}""";
    private static final String COMENTARIO = "{\"contenido\":\"Muy buen aporte\"}";
    private static final String CATEGORIA = "{\"nombre\":\"Música\",\"icono\":\"bi-music-note\",\"color\":\"#FF0000\"}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CategoriaService categoriaService;
    @MockitoBean
    private TemaService temaService;
    @MockitoBean
    private ComentarioService comentarioService;

    private final CategoriaResponse categoria = new CategoriaResponse(1L, "Tecnología", "Todo sobre tecnología",
            "bi-cpu", "#123456");
    private final TemaResponse tema = new TemaResponse(1L, "Mi primer tema", "Contenido", LocalDateTime.now(),
            EstadoPublicacion.ACTIVO, null, 1L, "Tecnología", 10L, "Ana", 2, 5, List.of(10L), "#5B4BDB", "bio",
            LocalDate.of(2026, 1, 1));
    private final ComentarioResponse comentario = new ComentarioResponse(100L, "Muy buen aporte",
            LocalDateTime.now(), EstadoPublicacion.ACTIVO, null, 1L, 10L, "Ana", "#5B4BDB", "USUARIO");

    // ---------- público ----------

    @Test
    void infoYEstadisticasSonPublicos() throws Exception {
        when(temaService.estadisticas()).thenReturn(new EstadisticasResponse(5, 12, 3));
        mvc.perform(get("/api/info")).andExpect(status().isOk()).andExpect(jsonPath("$.servicio").value("ms-foro"));
        mvc.perform(get("/api/estadisticas")).andExpect(status().isOk()).andExpect(jsonPath("$.comentarios").value(12));
    }

    @Test
    void categoriasPublicas() throws Exception {
        when(categoriaService.listar()).thenReturn(List.of(categoria));
        when(categoriaService.obtener(1L)).thenReturn(categoria);
        when(categoriaService.resumen()).thenReturn(List.of(new CategoriaResumenResponse(1L, "Tecnología", 4L)));
        when(temaService.listarPorCategoria(1L)).thenReturn(List.of(tema));

        mvc.perform(get("/api/categorias")).andExpect(status().isOk()).andExpect(jsonPath("$[0].nombre").value("Tecnología"));
        mvc.perform(get("/api/categorias/1")).andExpect(status().isOk()).andExpect(jsonPath("$.icono").value("bi-cpu"));
        mvc.perform(get("/api/categorias/resumen")).andExpect(status().isOk()).andExpect(jsonPath("$[0].totalTemas").value(4));
        mvc.perform(get("/api/categorias/1/temas")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void temasPublicos() throws Exception {
        when(temaService.listar()).thenReturn(List.of(tema));
        when(temaService.obtener(eq(1L), isNull())).thenReturn(tema);
        when(temaService.buscar("angular")).thenReturn(List.of(tema));
        when(temaService.listarPorCategoria(1L)).thenReturn(List.of(tema));
        when(temaService.listarPorUsuario(10L)).thenReturn(List.of(tema));
        when(temaService.registrarVista(eq(1L), isNull())).thenReturn(tema);
        when(comentarioService.listarPorTema(eq(1L), isNull())).thenReturn(List.of(comentario));
        when(comentarioService.obtener(eq(100L), isNull())).thenReturn(comentario);

        mvc.perform(get("/api/temas")).andExpect(status().isOk()).andExpect(jsonPath("$[0].likes[0]").value(10));
        mvc.perform(get("/api/temas/1")).andExpect(status().isOk()).andExpect(jsonPath("$.titulo").value("Mi primer tema"));
        mvc.perform(get("/api/temas/buscar").param("q", "angular")).andExpect(status().isOk());
        mvc.perform(get("/api/temas/categoria/1")).andExpect(status().isOk());
        mvc.perform(get("/api/temas/usuario/10")).andExpect(status().isOk());
        mvc.perform(post("/api/temas/1/vistas")).andExpect(status().isOk()).andExpect(jsonPath("$.vistas").value(5));
        mvc.perform(get("/api/temas/1/comentarios")).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(100));
        mvc.perform(get("/api/comentarios/100")).andExpect(status().isOk()).andExpect(jsonPath("$.autor").value("Ana"));
    }

    @Test
    void temaInexistenteDevuelve404() throws Exception {
        when(temaService.obtener(eq(99L), any())).thenThrow(new RecursoNoEncontradoException("No existe un tema con id 99"));
        mvc.perform(get("/api/temas/99")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("No existe un tema con id 99"));
    }

    @Test
    void idInvalidoDevuelve400() throws Exception {
        mvc.perform(get("/api/temas/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void rutaInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/temas/1/no-existe")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("La ruta solicitada no existe"));
    }

    // ---------- seguridad ----------

    @Test
    void publicarSinLoginDevuelve401() throws Exception {
        mvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON).content(TEMA))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensaje").value("Debes autenticarte con un email y contraseña válidos"));
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void crearCategoriaSinSerAdminDevuelve403() throws Exception {
        mvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON).content(CATEGORIA))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Tu rol no tiene permisos para realizar esta acción"));
    }

    // ---------- usuario autenticado ----------

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void publicarEditarYEliminarTema() throws Exception {
        when(temaService.crear(any(), any())).thenReturn(tema);
        when(temaService.actualizar(eq(1L), any(), any())).thenReturn(tema);
        when(temaService.alternarLike(eq(1L), any())).thenReturn(tema);

        mvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON).content(TEMA))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(1));
        mvc.perform(put("/api/temas/1").contentType(MediaType.APPLICATION_JSON).content(TEMA))
                .andExpect(status().isOk());
        mvc.perform(put("/api/temas/1/like")).andExpect(status().isOk());
        mvc.perform(delete("/api/temas/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Tema con id 1 eliminado correctamente"));
        verify(temaService).eliminar(eq(1L), any());
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void temaInvalidoDevuelve400ConDetalles() throws Exception {
        mvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON)
                .content("{\"titulo\":\"Hi\",\"contenido\":\"corto\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.titulo").exists())
                .andExpect(jsonPath("$.detalles.categoriaId").exists());
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void jsonMalFormadoDevuelve400() throws Exception {
        mvc.perform(post("/api/temas").contentType(MediaType.APPLICATION_JSON).content("{malo"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "otro@foro.cl", roles = "USUARIO")
    void editarTemaAjenoDevuelve403() throws Exception {
        when(temaService.actualizar(eq(1L), any(), any())).thenThrow(new AccesoDenegadoException("Solo el autor"));
        mvc.perform(put("/api/temas/1").contentType(MediaType.APPLICATION_JSON).content(TEMA))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.mensaje").value("Solo el autor"));
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void comentarEditarYEliminar() throws Exception {
        when(comentarioService.crear(eq(1L), any(), any())).thenReturn(comentario);
        when(comentarioService.actualizar(eq(100L), any(), any())).thenReturn(comentario);

        mvc.perform(post("/api/temas/1/comentarios").contentType(MediaType.APPLICATION_JSON).content(COMENTARIO))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(100));
        mvc.perform(put("/api/comentarios/100").contentType(MediaType.APPLICATION_JSON).content(COMENTARIO))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/comentarios/100")).andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Comentario con id 100 eliminado correctamente"));
    }

    @Test
    @WithMockUser(username = "ana@foro.cl", roles = "USUARIO")
    void comentarTemaBaneadoDevuelve409() throws Exception {
        when(comentarioService.crear(eq(2L), any(), any())).thenThrow(new ConflictoException("No se puede comentar"));
        mvc.perform(post("/api/temas/2/comentarios").contentType(MediaType.APPLICATION_JSON).content(COMENTARIO))
                .andExpect(status().isConflict());
    }

    // ---------- administrador ----------

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void crudDeCategoriasComoAdmin() throws Exception {
        when(categoriaService.crear(any())).thenReturn(categoria);
        when(categoriaService.actualizar(eq(1L), any())).thenReturn(categoria);

        mvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON).content(CATEGORIA))
                .andExpect(status().isCreated());
        mvc.perform(put("/api/categorias/1").contentType(MediaType.APPLICATION_JSON).content(CATEGORIA))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/categorias/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Categoría con id 1 eliminada correctamente"));
    }

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void eliminarCategoriaConTemasDevuelve409() throws Exception {
        doThrow(new ConflictoException("tiene temas")).when(categoriaService).eliminar(1L);
        mvc.perform(delete("/api/categorias/1")).andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void errorDeIntegridadDevuelve409YErrorInesperado500() throws Exception {
        when(categoriaService.crear(any())).thenThrow(new DataIntegrityViolationException("dup"));
        mvc.perform(post("/api/categorias").contentType(MediaType.APPLICATION_JSON).content(CATEGORIA))
                .andExpect(status().isConflict());
        when(categoriaService.actualizar(eq(1L), any())).thenThrow(new IllegalStateException("boom"));
        mvc.perform(put("/api/categorias/1").contentType(MediaType.APPLICATION_JSON).content(CATEGORIA))
                .andExpect(status().isInternalServerError());
    }

    @Test
    @WithMockUser(username = "admin@foro.cl", roles = "ADMIN")
    void metodoNoSoportadoDevuelve405() throws Exception {
        mvc.perform(patch("/api/categorias/1")).andExpect(status().isMethodNotAllowed());
    }
}
