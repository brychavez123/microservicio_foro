package com.duoc.foro.dto;

import com.duoc.foro.model.Categoria;

public record CategoriaResponse(Long id, String nombre, String descripcion, String icono, String color) {

    public static CategoriaResponse from(Categoria categoria) {
        return new CategoriaResponse(categoria.getId(), categoria.getNombre(), categoria.getDescripcion(),
                categoria.getIcono(), categoria.getColor());
    }
}
