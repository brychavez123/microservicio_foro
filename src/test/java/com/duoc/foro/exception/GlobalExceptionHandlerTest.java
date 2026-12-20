package com.duoc.foro.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.MissingServletRequestParameterException;

import com.duoc.foro.dto.ErrorResponse;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void parametroFaltanteDevuelve400() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/temas/buscar");
        ResponseEntity<ErrorResponse> r = handler.parametroFaltante(
                new MissingServletRequestParameterException("q", "String"), req);
        assertThat(r.getStatusCode().value()).isEqualTo(400);
        assertThat(r.getBody().mensaje()).isEqualTo("Falta el parámetro obligatorio 'q'");
        assertThat(r.getBody().path()).isEqualTo("/api/temas/buscar");
    }
}
