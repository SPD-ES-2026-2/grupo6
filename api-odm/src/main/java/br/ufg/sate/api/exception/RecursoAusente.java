package br.ufg.sate.api.exception;

/** Entidade ou referência que não existe no banco da API. */
public class RecursoAusente extends RuntimeException {

    public RecursoAusente(String mensagem) {
        super(mensagem);
    }
}
