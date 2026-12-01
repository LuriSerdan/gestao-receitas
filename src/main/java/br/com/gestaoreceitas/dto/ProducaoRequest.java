package br.com.gestaoreceitas.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Registro de produção: a receita inteira feita [lotes] vez(es).
 * A data é opcional (hoje, se vazia) e não pode estar no futuro.
 */
public record ProducaoRequest(

        @NotNull(message = "Selecione a receita.")
        Long receitaId,

        @NotNull(message = "Informe quantas vezes a receita foi feita.")
        @Min(value = 1, message = "Informe pelo menos 1 lote.")
        @Max(value = 1000, message = "Informe no máximo 1000 lotes.")
        Integer lotes,

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dataProducao,

        @Size(max = 255, message = "A observação deve ter no máximo 255 caracteres.")
        String observacao
) {
}
