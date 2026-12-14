package com.duoc.foro.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.duoc.foro.dto.EstadisticasResponse;
import com.duoc.foro.service.TemaService;

import lombok.RequiredArgsConstructor;

/** Público: números que se muestran en la portada del foro. */
@RestController
@RequestMapping("/api/estadisticas")
@RequiredArgsConstructor
public class EstadisticasController {

    private final TemaService temaService;

    @GetMapping
    public ResponseEntity<EstadisticasResponse> estadisticas() {
        return ResponseEntity.ok(temaService.estadisticas());
    }
}
