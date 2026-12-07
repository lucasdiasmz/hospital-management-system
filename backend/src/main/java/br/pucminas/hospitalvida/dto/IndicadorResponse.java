package br.pucminas.hospitalvida.dto;

import java.util.Map;

public record IndicadorResponse(
        long consultasConcluidas,
        Map<String, Long> atendimentosPorModalidade,
        long quartosDisponiveis,
        long quartosOcupados,
        Map<String, Long> atendimentosPorProfissional) {
}
