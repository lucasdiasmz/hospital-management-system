package br.pucminas.hospitalvida.service;

import java.util.List;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospitalvida.dto.HistoricoPacienteResponse;
import br.pucminas.hospitalvida.model.Atendimento;
import br.pucminas.hospitalvida.model.Internacao;
import br.pucminas.hospitalvida.model.Paciente;

/** Junta em uma resposta tudo o que foi registrado sobre o paciente. */
@Service
@Transactional(readOnly = true)
public class HistoricoPacienteService {

    private final PacienteService pacienteService;
    private final AtendimentoService atendimentoService;
    private final InternacaoService internacaoService;

    public HistoricoPacienteService(PacienteService pacienteService, AtendimentoService atendimentoService,
                                    InternacaoService internacaoService) {
        this.pacienteService = pacienteService;
        this.atendimentoService = atendimentoService;
        this.internacaoService = internacaoService;
    }

    public HistoricoPacienteResponse doPaciente(Long pacienteId) {
        Paciente paciente = pacienteService.buscarPorId(pacienteId);
        List<Atendimento> atendimentos = atendimentoService.listar(pacienteId, null, null, "data");
        List<Internacao> internacoes = internacaoService.doPaciente(pacienteId);
        List<String> observacoes = Stream.concat(
                        atendimentos.stream().map(Atendimento::getObservacoes),
                        internacoes.stream().map(Internacao::getObservacoes))
                .filter(texto -> texto != null && !texto.isBlank())
                .toList();
        return new HistoricoPacienteResponse(paciente, atendimentos, internacoes, observacoes);
    }
}
