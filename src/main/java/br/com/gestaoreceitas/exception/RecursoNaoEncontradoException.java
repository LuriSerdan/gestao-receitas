package br.com.gestaoreceitas.exception;

/** Recurso inexistente (resulta em HTTP 404 na API). */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
