package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.UnidadeMedida;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Dados de entrada para criar ou editar um ingrediente.
 *
 * Exemplo: pacote de 1 kg de farinha por R$ 8,00 ->
 * {"nome":"Farinha de trigo","unidadeMedida":"KG","quantidadeCompra":1,"precoCompra":8.00}
 */
public record IngredienteRequest(

        @NotBlank(message = "Informe o nome do ingrediente.")
        @Size(max = 100, message = "O nome deve ter no máximo 100 caracteres.")
        String nome,

        @NotNull(message = "Informe a unidade de medida (G, KG, ML, L ou UN).")
        UnidadeMedida unidadeMedida,

        @NotNull(message = "Informe o preço de compra.")
        @DecimalMin(value = "0.0", inclusive = false, message = "O preço de compra deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O preço deve ter no máximo 2 casas decimais.")
        BigDecimal precoCompra,

        @NotNull(message = "Informe a quantidade correspondente ao preço de compra.")
        @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade de compra deve ser maior que zero.")
        @Digits(integer = 9, fraction = 3, message = "A quantidade deve ter no máximo 3 casas decimais.")
        BigDecimal quantidadeCompra,

        @DecimalMin(value = "0.0", message = "O estoque não pode ser negativo.")
        @Digits(integer = 9, fraction = 3, message = "O estoque deve ter no máximo 3 casas decimais.")
        BigDecimal estoqueAtual,

        @DecimalMin(value = "0.0", message = "O estoque mínimo não pode ser negativo.")
        @Digits(integer = 9, fraction = 3, message = "O estoque mínimo deve ter no máximo 3 casas decimais.")
        BigDecimal estoqueMinimo
) {

    /** Sem estoque mínimo. */
    public IngredienteRequest(String nome, UnidadeMedida unidadeMedida, BigDecimal precoCompra,
                              BigDecimal quantidadeCompra, BigDecimal estoqueAtual) {
        this(nome, unidadeMedida, precoCompra, quantidadeCompra, estoqueAtual, null);
    }
}
