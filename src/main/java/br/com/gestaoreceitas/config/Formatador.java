package br.com.gestaoreceitas.config;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formatação de valores para as páginas (padrão brasileiro).
 * Usado nos templates como ${@fmt.moeda(valor)}.
 */
@Component("fmt")
public class Formatador {

    private static final Locale BRASIL = Locale.of("pt", "BR");
    private static final DecimalFormatSymbols SIMBOLOS = DecimalFormatSymbols.getInstance(BRASIL);
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String VAZIO = "—";

    /** R$ 1.234,56 */
    public String moeda(BigDecimal valor) {
        if (valor == null) {
            return VAZIO;
        }
        NumberFormat formato = NumberFormat.getCurrencyInstance(BRASIL);
        return formato.format(valor.setScale(2, RoundingMode.HALF_UP));
    }

    /** 30% ou 12,5% */
    public String percentual(BigDecimal valor) {
        if (valor == null) {
            return VAZIO;
        }
        return new DecimalFormat("#,##0.##", SIMBOLOS).format(valor) + "%";
    }

    /** 1.500 ou 0,25 (sem zeros desnecessários) */
    public String quantidade(BigDecimal valor) {
        if (valor == null) {
            return VAZIO;
        }
        return new DecimalFormat("#,##0.###", SIMBOLOS).format(valor);
    }

    public String data(LocalDateTime data) {
        return data == null ? VAZIO : DATA.format(data);
    }

    public String dataHora(LocalDateTime data) {
        return data == null ? VAZIO : DATA_HORA.format(data);
    }
}
