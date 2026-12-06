package br.pucminas.hospitalvida.exception;

/**
 * Lançada quando o profissional escolhido não pode realizar aquele tipo de atendimento:
 * consulta de rotina sem ser clínico geral, consulta especializada de outra especialidade
 * ou procedimento cirúrgico com quem não é cirurgião.
 *
 * Herda de RegraNegocioException, então o GlobalExceptionHandler já devolve 422.
 * Responsável: Pessoa 1 (Sprint 3).
 */
public class ProfissionalIncompativelException extends RegraNegocioException {

    public ProfissionalIncompativelException(String mensagem) {
        super(mensagem);
    }
}
