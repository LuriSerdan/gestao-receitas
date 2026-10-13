package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.Receita;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Receita completa, com ingredientes e resumo financeiro (valores com 2 casas). */
public record ReceitaResponse(
        Long id,
        String nome,
        String descricao,
        String modoPreparo,
        Long categoriaId,
        String categoriaNome,
        Integer porcoes,
        BigDecimal margemLucro,
        BigDecimal custoTotal,
        BigDecimal custoPorPorcao,
        BigDecimal precoVendaSugerido,
        BigDecimal lucroEstimado,
        String imagemUrl,
        LocalDateTime dataCriacao,
        LocalDateTime dataAtualizacao,
        List<ItemReceitaResponse> ingredientes
) {

    public static ReceitaResponse de(Receita receita) {
        return new ReceitaResponse(
                receita.getId(),
                receita.getNome(),
                receita.getDescricao(),
                receita.getModoPreparo(),
                receita.getCategoria().getId(),
                receita.getCategoria().getNome(),
                receita.getPorcoes(),
                Valores.duasCasas(receita.getMargemLucro()),
                Valores.duasCasas(receita.getCustoTotal()),
                Valores.duasCasas(receita.getCustoPorPorcao()),
                Valores.duasCasas(receita.getPrecoVendaSugerido()),
                Valores.duasCasas(receita.getLucroEstimado()),
                receita.getImagemUrl(),
                receita.getDataCriacao(),
                receita.getDataAtualizacao(),
                receita.getItens().stream().map(ItemReceitaResponse::de).toList());
    }
}
