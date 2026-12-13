package com.duoc.foro.dto;

/** Números de la portada: temas activos, comentarios activos y miembros registrados. */
public record EstadisticasResponse(long temas, long comentarios, long usuarios) {
}
