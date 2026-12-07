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

        List<Quarto> quartos = quartoRepository.findAll();
        long quartosDisponiveis = quartos.stream().filter(Quarto::possuiVaga).count();
        long quartosOcupados = quartos.stream().filter(quarto -> quarto.getOcupacaoAtual() > 0).count();

        return new IndicadorResponse(consultasConcluidas, porModalidade, quartosDisponiveis, quartosOcupados,
                porProfissional);
    }
}
