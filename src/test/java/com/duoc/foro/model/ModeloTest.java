package com.duoc.foro.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

class ModeloTest {

    @Test
    void temaNuevoQuedaActivoConFecha() {
        Tema t = new Tema();
        t.prePersist();
        assertThat(t.getEstado()).isEqualTo(EstadoPublicacion.ACTIVO);
        assertThat(t.getFechaCreacion()).isNotNull();
        assertThat(t.getLikes()).isEmpty();
    }

    @Test
    void temaRespetaValoresExistentes() {
        Tema t = new Tema();
        LocalDateTime fecha = LocalDateTime.of(2020, 1, 1, 0, 0);
        t.setFechaCreacion(fecha);
        t.setEstado(EstadoPublicacion.BANEADO);
        t.prePersist();
        assertThat(t.getEstado()).isEqualTo(EstadoPublicacion.BANEADO);
        assertThat(t.getFechaCreacion()).isEqualTo(fecha);
    }

    @Test
    void comentarioNuevoQuedaActivoConFecha() {
        Comentario c = new Comentario();
        c.prePersist();
        assertThat(c.getEstado()).isEqualTo(EstadoPublicacion.ACTIVO);
        assertThat(c.getFecha()).isNotNull();
    }

    @Test
    void comentarioRespetaValoresExistentes() {
        Comentario c = new Comentario();
        LocalDateTime fecha = LocalDateTime.of(2020, 1, 1, 0, 0);
        c.setFecha(fecha);
        c.setEstado(EstadoPublicacion.BANEADO);
        c.prePersist();
        assertThat(c.getEstado()).isEqualTo(EstadoPublicacion.BANEADO);
        assertThat(c.getFecha()).isEqualTo(fecha);
    }
}
