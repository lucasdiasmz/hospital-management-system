package br.pucminas.hospitalvida.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospitalvida.dto.IndicadorResponse;
import br.pucminas.hospitalvida.exception.RegraNegocioException;
import br.pucminas.hospitalvida.model.Atendimento;
import br.pucminas.hospitalvida.model.Consulta;
import br.pucminas.hospitalvida.model.Quarto;
import br.pucminas.hospitalvida.model.enums.SituacaoConsulta;
import br.pucminas.hospitalvida.model.enums.SituacaoQuarto;
import br.pucminas.hospitalvida.repository.AtendimentoRepository;
import br.pucminas.hospitalvida.repository.QuartoRepository;

@Service
public class IndicadorService {

    private final AtendimentoRepository atendimentoRepository;
    private final QuartoRepository quartoRepository;

    public IndicadorService(AtendimentoRepository atendimentoRepository, QuartoRepository quartoRepository) {
        this.atendimentoRepository = atendimentoRepository;
        this.quartoRepository = quartoRepository;
    }

    @Transactional(readOnly = true)
    public IndicadorResponse calcular(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null) {
            throw new RegraNegocioException("Informe as datas de início e fim do período.");
        }
        if (inicio.isAfter(fim)) {
            throw new RegraNegocioException("A data de início não pode ser posterior à data de fim.");
        }

        List<Atendimento> atendimentos = FiltroAtendimento.filtrar(atendimentoRepository.findAll(),
                FiltroAtendimento.noPeriodo(inicio, fim));
        long consultasConcluidas = atendimentos.stream()
                .filter(atendimento -> atendimento instanceof Consulta consulta
                        && consulta.getSituacao() == SituacaoConsulta.CONCLUIDA)
                .count();

        Function<Atendimento, String> modalidade = Atendimento::getTipo;
        Function<Atendimento, String> profissional = atendimento -> atendimento.getProfissional() == null
                ? "Sem profissional"
                : atendimento.getProfissional().getNome() + " (" + atendimento.getProfissional().getId() + ")";

        Map<String, Long> porModalidade = atendimentos.stream()
                .collect(Collectors.groupingBy(modalidade, Collectors.counting()));
        Map<String, Long> porProfissional = atendimentos.stream()
                .collect(Collectors.groupingBy(profissional, Collectors.counting()));

        Function<Quarto, String> situacaoDoQuarto = quarto -> quarto.getSituacao().name();
        Map<String, Long> quartosPorSituacao = quartoRepository.findAll().stream()
                .collect(Collectors.groupingBy(situacaoDoQuarto, Collectors.counting()));
        long quartosDisponiveis = contar(quartosPorSituacao, SituacaoQuarto.DISPONIVEL)
                + contar(quartosPorSituacao, SituacaoQuarto.PARCIALMENTE_OCUPADO);
        long quartosOcupados = contar(quartosPorSituacao, SituacaoQuarto.LOTADO);
        long quartosIndisponiveis = contar(quartosPorSituacao, SituacaoQuarto.INDISPONIVEL);

        return new IndicadorResponse(consultasConcluidas, porModalidade, quartosDisponiveis, quartosOcupados,
                quartosIndisponiveis, quartosPorSituacao, porProfissional);
    }

    private static long contar(Map<String, Long> porSituacao, SituacaoQuarto situacao) {
        return porSituacao.getOrDefault(situacao.name(), 0L);
    }
}
