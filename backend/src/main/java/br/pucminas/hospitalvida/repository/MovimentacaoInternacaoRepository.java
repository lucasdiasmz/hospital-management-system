package br.pucminas.hospitalvida.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import br.pucminas.hospitalvida.model.MovimentacaoInternacao;

public interface MovimentacaoInternacaoRepository extends JpaRepository<MovimentacaoInternacao, Long> {

    List<MovimentacaoInternacao> findByInternacao_IdOrderByDataEntradaAscIdAsc(Long internacaoId);
}
