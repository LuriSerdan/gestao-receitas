package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.UnidadeMedida;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Entrada (compra) de um ingrediente no estoque. A unidade pode ser qualquer uma compatível com a de compra. */
public record EntradaEstoqueRequest(

        @NotNull(message = "Informe a quantidade que entrou no estoque.")
        @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade deve ser maior que zero.")
        @Digits(integer = 9, fraction = 3, message = "A quantidade deve ter no máximo 3 casas decimais.")
        BigDecimal quantidade,

        @NotNull(message = "Informe a unidade da quantidade.")
        UnidadeMedida unidadeMedida,

        @Size(max = 255, message = "A observação deve ter no máximo 255 caracteres.")
        String observacao
) {
}
