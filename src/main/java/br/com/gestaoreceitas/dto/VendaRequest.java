package br.com.gestaoreceitas.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Registro de venda. A data é opcional (hoje, se vazia) e não pode estar no futuro.
 * O preço por porção é opcional: vazio usa o preço sugerido da receita dividido pelas porções.
 */
public record VendaRequest(

        @NotNull(message = "Selecione a receita vendida.")
        Long receitaId,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dataVenda,

        @NotNull(message = "Informe quantas porções foram vendidas.")
        @Min(value = 1, message = "Informe pelo menos 1 porção.")
        @Max(value = 100000, message = "Informe no máximo 100000 porções.")
        Integer quantidadePorcoes,

        @DecimalMin(value = "0.0", inclusive = false, message = "O preço por porção deve ser maior que zero.")
        @Digits(integer = 10, fraction = 2, message = "O preço deve ter no máximo 2 casas decimais.")
        BigDecimal precoUnitario,

        @Size(max = 255, message = "A observação deve ter no máximo 255 caracteres.")
        String observacao
) {
}
