package br.pucminas.hospitalvida.dto;

import java.util.List;

import br.pucminas.hospitalvida.model.Atendimento;
import br.pucminas.hospitalvida.model.Internacao;
import br.pucminas.hospitalvida.model.Paciente;

/**
 * Histórico médico do paciente: atendimentos (consultas, emergências e procedimentos),
 * internações e as observações registradas em cada um deles.
 */
public record HistoricoPacienteResponse(Paciente paciente, List<Atendimento> atendimentos,
                                        List<Internacao> internacoes, List<String> observacoes) {
}
