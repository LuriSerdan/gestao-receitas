package br.com.gestaoreceitas.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Arredondamento de apresentação: os valores são calculados e guardados com 4 casas
 * e mostrados com 2 casas nas respostas da API.
 */
final class Valores {

    private Valores() {
    }

    static BigDecimal duasCasas(BigDecimal valor) {
        return valor == null ? null : valor.setScale(2, RoundingMode.HALF_UP);
    }
}
