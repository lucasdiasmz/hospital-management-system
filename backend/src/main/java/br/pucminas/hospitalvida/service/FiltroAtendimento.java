package br.pucminas.hospitalvida.service;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Predicate;

import br.pucminas.hospitalvida.model.Atendimento;
import br.pucminas.hospitalvida.model.AtendimentoEmergencia;
import br.pucminas.hospitalvida.model.Consulta;
import br.pucminas.hospitalvida.model.ProcedimentoCirurgico;

public final class FiltroAtendimento {

    private FiltroAtendimento() {
    }

    public static Predicate<Atendimento> doPaciente(Long id) {
        return atendimento -> id == null
                || atendimento.getPaciente() != null && id.equals(atendimento.getPaciente().getId());
    }

    public static Predicate<Atendimento> doProfissional(Long id) {
        return atendimento -> id == null
                || atendimento.getProfissional() != null && id.equals(atendimento.getProfissional().getId());
    }

    /**
     * Situação de qualquer modalidade: consulta (SituacaoConsulta), emergência (StatusEmergencia)
     * ou procedimento (StatusProcedimento). É a única regra que sabe onde cada modalidade guarda a situação.
     */
    public static Enum<?> situacaoDe(Atendimento atendimento) {
        if (atendimento instanceof Consulta consulta) {
            return consulta.getSituacao();
        }
        if (atendimento instanceof AtendimentoEmergencia emergencia) {
            return emergencia.getStatus();
        }
        if (atendimento instanceof ProcedimentoCirurgico procedimento) {
            return procedimento.getStatus();
        }
        return null;
    }

    /** Situação pelo nome (ex.: "AGENDADA", "aguardando"); vazio ou null não filtra. */
    public static Predicate<Atendimento> naSituacao(String situacao) {
        return atendimento -> {
            if (situacao == null || situacao.isBlank()) {
                return true;
            }
            Enum<?> atual = situacaoDe(atendimento);
            return atual != null && situacao.equalsIgnoreCase(atual.name());
        };
    }

    /** Mesmo filtro, recebendo o enum direto (ex.: SituacaoConsulta.AGENDADA). */
    public static Predicate<Atendimento> naSituacao(Enum<?> situacao) {
        return naSituacao(situacao == null ? null : situacao.name());
    }

    public static Predicate<Atendimento> noPeriodo(LocalDate inicio, LocalDate fim) {
        return atendimento -> atendimento.getData() != null
                && (inicio == null || !atendimento.getData().isBefore(inicio))
                && (fim == null || !atendimento.getData().isAfter(fim));
    }

    public static Predicate<Atendimento> doTipo(String tipo) {
        return atendimento -> tipo == null || tipo.isBlank()
                || tipo.equalsIgnoreCase(atendimento.getTipo());
    }

    public static <T> List<T> filtrar(List<T> itens, Predicate<? super T> filtro) {
        return itens.stream().filter(filtro).toList();
    }
}
