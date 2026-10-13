package br.com.gestaoreceitas.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

/**
 * Dados de entrada para criar ou editar uma receita.
 * Os custos, o preço sugerido e o lucro NÃO são informados: são calculados pelo sistema.
 */
public record ReceitaRequest(

        @NotBlank(message = "Informe o nome da receita.")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres.")
        String nome,

        @Size(max = 5000, message = "A descrição deve ter no máximo 5000 caracteres.")
        String descricao,

        @Size(max = 20000, message = "O modo de preparo deve ter no máximo 20000 caracteres.")
        String modoPreparo,

        @NotNull(message = "Informe a categoria.")
        Long categoriaId,

        @NotNull(message = "Informe a quantidade de porções.")
        @Min(value = 1, message = "A receita deve render pelo menos 1 porção.")
        @Max(value = 10000, message = "A quantidade de porções deve ser no máximo 10000.")
        Integer porcoes,

        @NotNull(message = "Informe a margem de lucro.")
        @DecimalMin(value = "0.0", message = "A margem de lucro não pode ser negativa.")
        @DecimalMax(value = "100.0", inclusive = false, message = "A margem de lucro deve ser menor que 100%.")
        @Digits(integer = 3, fraction = 2, message = "A margem deve ter no máximo 2 casas decimais.")
        BigDecimal margemLucro,

        @Size(max = 500, message = "O endereço da imagem deve ter no máximo 500 caracteres.")
        String imagemUrl,

        @NotEmpty(message = "Adicione pelo menos um ingrediente.")
        List<@Valid @NotNull(message = "Ingrediente inválido.") ItemReceitaRequest> ingredientes
) {
}
