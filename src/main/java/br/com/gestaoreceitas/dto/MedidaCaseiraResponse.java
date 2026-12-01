package br.com.gestaoreceitas.dto;

import br.com.gestaoreceitas.model.MedidaCaseira;
import br.com.gestaoreceitas.model.UnidadeMedida;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Medida caseira de um ingrediente.
 *
 * @param rotulo texto pronto para listas, ex.: "xícara (chá) (120 g)"
 */
public record MedidaCaseiraResponse(
        Long id,
        Long ingredienteId,
        String nome,
        BigDecimal quantidade,
        UnidadeMedida unidadeMedida,
        String unidadeSigla,
        String rotulo
) {

    public static MedidaCaseiraResponse de(MedidaCaseira medida) {
        String quantidade = new DecimalFormat("#,##0.###", DecimalFormatSymbols.getInstance(
                Locale.forLanguageTag("pt-BR"))).format(medida.getQuantidade());
        return new MedidaCaseiraResponse(
                medida.getId(),
                medida.getIngrediente().getId(),
                medida.getNome(),
                medida.getQuantidade(),
                medida.getUnidadeMedida(),
                medida.getUnidadeMedida().getSigla(),
                medida.getNome() + " (" + quantidade + " " + medida.getUnidadeMedida().getSigla() + ")");
    }
}
