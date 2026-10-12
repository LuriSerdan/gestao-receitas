package br.com.gestaoreceitas.exception;

/** Tentativa de cadastrar algo que já existe (resulta em HTTP 409 na API). */
public class RecursoDuplicadoException extends RuntimeException {

    private final String campo;

    public RecursoDuplicadoException(String campo, String mensagem) {
        super(mensagem);
        this.campo = campo;
    }

    /** Nome do campo do formulário relacionado ao conflito (ex.: "email"). */
    public String getCampo() {
        return campo;
    }
}
