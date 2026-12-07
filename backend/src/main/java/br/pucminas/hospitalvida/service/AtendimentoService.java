package br.pucminas.hospitalvida.service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospitalvida.exception.RegraNegocioException;
import br.pucminas.hospitalvida.model.Atendimento;
import br.pucminas.hospitalvida.model.AtendimentoEmergencia;
import br.pucminas.hospitalvida.repository.AtendimentoRepository;

@Service
public class AtendimentoService {

    private static final Comparator<Atendimento> POR_DATA =
            Comparator.comparing(Atendimento::getData, Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Atendimento::getHorario, Comparator.nullsLast(Comparator.naturalOrder()));

    private static final Comparator<Atendimento> POR_PACIENTE =
            Comparator.comparing((Atendimento atendimento) -> atendimento.getPaciente() == null
                            ? null : atendimento.getPaciente().getNome(),
                    Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                    .thenComparing(POR_DATA);

    private final AtendimentoRepository repository;

    public AtendimentoService(AtendimentoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Atendimento> listar(Long pacienteId, Long profissionalId, String tipo, String ordem) {
        return listar(pacienteId, profissionalId, tipo, ordem, null);
    }

    @Transactional(readOnly = true)
    public List<Atendimento> listar(Long pacienteId, Long profissionalId, String tipo, String ordem, String situacao) {
        Predicate<Atendimento> filtro = FiltroAtendimento.doPaciente(pacienteId)
                .and(FiltroAtendimento.doProfissional(profissionalId))
                .and(FiltroAtendimento.doTipo(tipo))
                .and(FiltroAtendimento.naSituacao(situacao));
        Comparator<Atendimento> ordenacao = ordenacao(ordem);
        return FiltroAtendimento.filtrar(repository.findAll(), filtro).stream()
                .sorted(ordenacao)
                .toList();
    }

    private Comparator<Atendimento> ordenacao(String ordem) {
        if (ordem == null || ordem.isBlank() || "data".equalsIgnoreCase(ordem)) {
            return POR_DATA;
        }
        return switch (ordem.toLowerCase(Locale.ROOT)) {
            case "paciente" -> POR_PACIENTE;
            case "prioridade" -> Comparator
                    .comparing((Atendimento atendimento) -> !(atendimento instanceof AtendimentoEmergencia))
                    .thenComparing((primeiro, segundo) -> {
                        if (primeiro instanceof AtendimentoEmergencia emergenciaPrimeiro
                                && segundo instanceof AtendimentoEmergencia emergenciaSegundo) {
                            return EmergenciaService.ORDEM_DA_FILA.compare(emergenciaPrimeiro, emergenciaSegundo);
                        }
                        return POR_DATA.compare(primeiro, segundo);
                    });
            default -> throw new RegraNegocioException(
                    "Ordem inválida. Use data, paciente ou prioridade.");
        };
    }
}
