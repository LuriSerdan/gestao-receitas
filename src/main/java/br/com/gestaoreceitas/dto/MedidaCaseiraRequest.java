package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.UnidadeMedida;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Nova medida caseira: 1 [nome] = [quantidade] [unidadeMedida]. Ex.: 1 xícara (chá) = 120 G. */
public record MedidaCaseiraRequest(

        @NotBlank(message = "Informe o nome da medida (ex.: xícara de chá).")
        @Size(max = 60, message = "O nome da medida deve ter no máximo 60 caracteres.")
        String nome,

        @NotNull(message = "Informe a quantidade equivalente.")
        @DecimalMin(value = "0.0", inclusive = false, message = "A quantidade equivalente deve ser maior que zero.")
        @Digits(integer = 9, fraction = 3, message = "A quantidade deve ter no máximo 3 casas decimais.")
        BigDecimal quantidade,

        @NotNull(message = "Informe a unidade da quantidade equivalente.")
        UnidadeMedida unidadeMedida
) {
}
