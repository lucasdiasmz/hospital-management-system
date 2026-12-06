package br.pucminas.hospitalvida.exception;

/**
 * Lançada quando um atendimento não pode ser marcado porque o horário já está ocupado:
 * o profissional já tem outro atendimento, o paciente já tem outro atendimento ao mesmo
 * tempo ou a sala cirúrgica já está reservada.
 *
 * Herda de RegraNegocioException, então o GlobalExceptionHandler já devolve 422.
 * Responsável: Pessoa 1 (Sprint 3).
 */
public class AtendimentoIndisponivelException extends RegraNegocioException {

    public AtendimentoIndisponivelException(String mensagem) {
        super(mensagem);
    }
}
