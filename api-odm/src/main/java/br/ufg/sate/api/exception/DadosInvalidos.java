package br.ufg.sate.api.exception;

/** Dados de entrada incompatíveis com o modelo documental. */
public class DadosInvalidos extends IllegalArgumentException {

    public DadosInvalidos(String mensagem) {
        super(mensagem);
    }

    public DadosInvalidos(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
