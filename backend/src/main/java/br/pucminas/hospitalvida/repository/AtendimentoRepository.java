package br.pucminas.hospitalvida.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.pucminas.hospitalvida.model.Atendimento;

/**
 * Enxerga todas as modalidades juntas (consultas, emergências e procedimentos),
 * porque estão na mesma tabela. Usado pela agenda para procurar conflitos de horário.
 * Responsável: Pessoa 1 (Sprint 3).
 */
public interface AtendimentoRepository extends JpaRepository<Atendimento, Long> {

    /** Atendimentos de um dia. Um procedimento que passa da meia-noite começa no dia anterior. */
    List<Atendimento> findByDataBetween(LocalDate inicio, LocalDate fim);
}
