package br.pucminas.hospitalvida.exception;

/**
 * Lançada quando se tenta internar ou transferir um paciente para um quarto que já está
 * com todos os leitos ocupados.
 *
 * Herda de RegraNegocioException, então o GlobalExceptionHandler já devolve 422.
 * Responsável: Pessoa 2 (Sprint 3).
 */
public class QuartoSemVagasException extends RegraNegocioException {

    public QuartoSemVagasException(String numeroQuarto, int capacidadeMaxima) {
        super("O quarto " + numeroQuarto + " está lotado (capacidade máxima: " + capacidadeMaxima + " leito(s)).");
    }
}
