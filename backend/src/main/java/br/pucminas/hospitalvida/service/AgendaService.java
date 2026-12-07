package br.pucminas.hospitalvida.service;

import java.util.List;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospitalvida.exception.AtendimentoIndisponivelException;
import br.pucminas.hospitalvida.model.Atendimento;
import br.pucminas.hospitalvida.model.Paciente;
import br.pucminas.hospitalvida.model.ProcedimentoCirurgico;
import br.pucminas.hospitalvida.model.Profissional;
import br.pucminas.hospitalvida.repository.AtendimentoRepository;

/**
 * Controle de disponibilidade da agenda (Sprint 3).
 *
 * Antes de salvar um atendimento novo, procura na agenda os atendimentos que ocupam o mesmo
 * período e confere cada regra de conflito:
 *   1. o profissional não pode ter dois atendimentos no mesmo horário;
 *   2. o paciente não pode ter dois atendimentos simultâneos;
 *   3. a sala cirúrgica não pode estar reservada para outro procedimento no mesmo período.
 *
 * Cada regra é uma RegraConflito: um BiPredicate (quando há conflito) e uma BiFunction
 * (a mensagem). Para criar uma regra nova é só acrescentar um item na lista REGRAS,
 * sem escrever outro método de verificação.
 *
 * Responsável: Pessoa 1 (Sprint 3).
 */
@Service
@Transactional(readOnly = true)
public class AgendaService {

    /** Uma regra de conflito entre o atendimento novo e um que já está na agenda. */
    public record RegraConflito(BiPredicate<Atendimento, Atendimento> conflita,
                                BiFunction<Atendimento, Atendimento, String> mensagem) {
    }

    public static final RegraConflito MESMO_PROFISSIONAL = new RegraConflito(
            (novo, existente) -> mesmo(novo.getProfissional(), existente.getProfissional()),
            (novo, existente) -> "O profissional " + novo.getProfissional().getNome()
                    + " já tem um atendimento em " + descrever(existente) + ".");

    public static final RegraConflito MESMO_PACIENTE = new RegraConflito(
            (novo, existente) -> mesmo(novo.getPaciente(), existente.getPaciente()),
            (novo, existente) -> "O paciente " + novo.getPaciente().getNome()
                    + " já tem um atendimento em " + descrever(existente) + ".");

    public static final RegraConflito MESMA_SALA = new RegraConflito(
            (novo, existente) -> novo instanceof ProcedimentoCirurgico p1
                    && existente instanceof ProcedimentoCirurgico p2
                    && p1.usaMesmaSala(p2),
            (novo, existente) -> "A sala " + ((ProcedimentoCirurgico) novo).getSalaCirurgica()
                    + " já está reservada para outro procedimento em " + descrever(existente) + ".");

    public static final List<RegraConflito> REGRAS = List.of(MESMO_PROFISSIONAL, MESMO_PACIENTE, MESMA_SALA);

    private final AtendimentoRepository repository;

    public AgendaService(AtendimentoRepository repository) {
        this.repository = repository;
    }

    /**
     * Lança AtendimentoIndisponivelException se o atendimento conflitar com algum outro da agenda.
     * Chamado pelos services antes do save (ConsultaService, ProcedimentoService).
     */
    public void verificarDisponibilidade(Atendimento novo) {
        // Procedures have no maximum duration, so older and future start dates may still overlap.
        verificarDisponibilidade(novo, repository.findAll());
    }

    /** Versão sem banco: recebe a agenda pronta. É a que os testes usam. */
    public static void verificarDisponibilidade(Atendimento novo, List<Atendimento> agenda) {
        if (!novo.ocupaAgenda()) {
            return;
        }
        agenda.stream()
                .filter(existente -> !mesmo(novo, existente))
                .filter(Atendimento::ocupaAgenda)
                .filter(novo::conflitaCom)
                .forEach(existente -> REGRAS.stream()
                        .filter(regra -> regra.conflita().test(novo, existente))
                        .findFirst()
                        .ifPresent(regra -> {
                            throw new AtendimentoIndisponivelException(regra.mensagem().apply(novo, existente));
                        }));
    }

    // ---------- Auxiliares ----------

    /**
     * Mesmo objeto, ou mesmo id quando os dois já foram salvos.
     * Compara pelo id (e não por equals) porque o JPA pode devolver cópias diferentes do mesmo registro.
     */
    private static boolean mesmo(Atendimento a, Atendimento b) {
        return a == b || a.getId() != null && a.getId().equals(b.getId());
    }

    private static boolean mesmo(Profissional a, Profissional b) {
        return a != null && b != null && (a == b || a.getId() != null && a.getId().equals(b.getId()));
    }

    private static boolean mesmo(Paciente a, Paciente b) {
        return a != null && b != null && (a == b || a.getId() != null && a.getId().equals(b.getId()));
    }

    private static String descrever(Atendimento a) {
        return String.format("%02d/%02d/%d às %s", a.getData().getDayOfMonth(), a.getData().getMonthValue(),
                a.getData().getYear(), a.getHorario());
    }
}
