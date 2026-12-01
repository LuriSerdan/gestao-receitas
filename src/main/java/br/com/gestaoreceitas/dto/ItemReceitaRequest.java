package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.UnidadeMedida;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Um ingrediente usado na receita: qual, quanto e em qual unidade (ex.: 250 G de farinha)
 * ou em qual medida caseira (ex.: 2 de "xícara (chá)", informando medidaId).
 * Quando medidaId é informado, a unidade é a da medida e unidadeMedida pode ficar vazio.
 */
public record ItemReceitaRequest(

        @NotNull(message = "Informe o ingrediente.")
        Long ingredienteId,

        @NotNull(message = "Informe a quantidade utilizada.")
        @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade deve ser maior que zero.")
        @Digits(integer = 9, fraction = 3, message = "A quantidade deve ter no máximo 3 casas decimais.")
        BigDecimal quantidade,

        UnidadeMedida unidadeMedida,

        Long medidaId
) {

    /** Item medido em unidade (sem medida caseira). */
    public ItemReceitaRequest(Long ingredienteId, BigDecimal quantidade, UnidadeMedida unidadeMedida) {
        this(ingredienteId, quantidade, unidadeMedida, null);
    }

    @AssertTrue(message = "Informe a unidade da quantidade (G, KG, ML, L ou UN) ou a medida caseira.")
    public boolean isUnidadeInformada() {
        return unidadeMedida != null || medidaId != null;
    }
}
