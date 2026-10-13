package br.com.gestaoreceitas.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

/**
 * Dados para calcular o resumo financeiro sem salvar a receita.
 * Usado pela tela de cadastro para atualizar o preço ao alterar a margem ou os ingredientes.
 */
public record SimulacaoRequest(

        @NotNull(message = "Informe a quantidade de porções.")
        @Min(value = 1, message = "A receita deve render pelo menos 1 porção.")
        @Max(value = 10000, message = "A quantidade de porções deve ser no máximo 10000.")
        Integer porcoes,

        @NotNull(message = "Informe a margem de lucro.")
        @DecimalMin(value = "0.0", message = "A margem de lucro não pode ser negativa.")
        @DecimalMax(value = "100.0", inclusive = false, message = "A margem de lucro deve ser menor que 100%.")
        @Digits(integer = 3, fraction = 2, message = "A margem deve ter no máximo 2 casas decimais.")
        BigDecimal margemLucro,

        @NotEmpty(message = "Adicione pelo menos um ingrediente.")
        List<@Valid @NotNull(message = "Ingrediente inválido.") ItemReceitaRequest> ingredientes
) {
}
