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

    public static Predicate<Atendimento> naSituacao(Enum<?> situacao) {
        return atendimento -> {
            if (situacao == null) {
                return true;
            }
            if (atendimento instanceof Consulta consulta) {
                return situacao.equals(consulta.getSituacao());
            }
            if (atendimento instanceof AtendimentoEmergencia emergencia) {
                return situacao.equals(emergencia.getStatus());
            }
            if (atendimento instanceof ProcedimentoCirurgico procedimento) {
                return situacao.equals(procedimento.getStatus());
            }
            return false;
        };
    }

    public static Predicate<Atendimento> naSituacao(String situacao) {
        return atendimento -> {
            if (situacao == null || situacao.isBlank()) {
                return true;
            }
            if (atendimento instanceof Consulta consulta) {
                return situacao.equalsIgnoreCase(consulta.getSituacao().name());
            }
            if (atendimento instanceof AtendimentoEmergencia emergencia) {
                return situacao.equalsIgnoreCase(emergencia.getStatus().name());
            }
            if (atendimento instanceof ProcedimentoCirurgico procedimento) {
                return situacao.equalsIgnoreCase(procedimento.getStatus().name());
            }
            return false;
        };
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
