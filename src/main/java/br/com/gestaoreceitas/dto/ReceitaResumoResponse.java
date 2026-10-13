package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Receita;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Receita na listagem (sem ingredientes nem modo de preparo). */
public record ReceitaResumoResponse(
        Long id,
        String nome,
        Long categoriaId,
        String categoriaNome,
        LocalDateTime dataCriacao,
        Integer porcoes,
        BigDecimal custoTotal,
        BigDecimal custoPorPorcao,
        BigDecimal margemLucro,
        BigDecimal precoVendaSugerido,
        BigDecimal lucroEstimado,
        String imagemUrl
) {

    public static ReceitaResumoResponse de(Receita receita) {
        return new ReceitaResumoResponse(
                receita.getId(),
                receita.getNome(),
                receita.getCategoria().getId(),
                receita.getCategoria().getNome(),
                receita.getDataCriacao(),
                receita.getPorcoes(),
                Valores.duasCasas(receita.getCustoTotal()),
                Valores.duasCasas(receita.getCustoPorPorcao()),
                Valores.duasCasas(receita.getMargemLucro()),
                Valores.duasCasas(receita.getPrecoVendaSugerido()),
                Valores.duasCasas(receita.getLucroEstimado()),
                receita.getImagemUrl());
    }
}
