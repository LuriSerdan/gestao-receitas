package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.UnidadeMedida;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/** Um ingrediente usado na receita: qual, quanto e em qual unidade (ex.: 250 G de farinha). */
public record ItemReceitaRequest(

        @NotNull(message = "Informe o ingrediente.")
        Long ingredienteId,

        @NotNull(message = "Informe a quantidade utilizada.")
        @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade deve ser maior que zero.")
        @Digits(integer = 9, fraction = 3, message = "A quantidade deve ter no máximo 3 casas decimais.")
        BigDecimal quantidade,

        @NotNull(message = "Informe a unidade da quantidade (G, KG, ML, L ou UN).")
        UnidadeMedida unidadeMedida
) {
}
