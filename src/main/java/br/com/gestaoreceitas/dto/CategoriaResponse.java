package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Categoria;

import java.time.LocalDateTime;

/** Dados de saída de uma categoria. */
public record CategoriaResponse(Long id, String nome, String descricao, LocalDateTime dataCriacao) {

    public static CategoriaResponse de(Categoria categoria) {
        return new CategoriaResponse(
                categoria.getId(),
                categoria.getNome(),
                categoria.getDescricao(),
                categoria.getDataCriacao());
    }
}
