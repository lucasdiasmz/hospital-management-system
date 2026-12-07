package br.pucminas.hospitalvida.dto;

import java.util.Map;

/**
 * Indicadores gerenciais.
 * Quartos: cada quarto entra em uma só contagem, então a soma das três dá o total de quartos.
 *   - quartosDisponiveis: aceitam internação (vazios ou com leito livre);
 *   - quartosOcupados: lotados, sem nenhum leito livre;
 *   - quartosIndisponiveis: bloqueados (ex.: manutenção).
 * quartosPorSituacao detalha os disponíveis em DISPONIVEL (vazio) e PARCIALMENTE_OCUPADO.
 */
public record IndicadorResponse(
        long consultasConcluidas,
        Map<String, Long> atendimentosPorModalidade,
        long quartosDisponiveis,
        long quartosOcupados,
        long quartosIndisponiveis,
        Map<String, Long> quartosPorSituacao,
        Map<String, Long> atendimentosPorProfissional) {
}
