package br.pucminas.hospitalvida.model;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * Um trecho da internação em um quarto: de quando o paciente entrou nele até quando saiu
 * (transferência, alta ou cancelamento). A movimentação atual fica com dataSaida nula.
 * Responsável: Pessoa 2 (Sprint 3).
 */
@Entity
public class MovimentacaoInternacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "internacao_id")
    private Internacao internacao;

    @ManyToOne
    @JoinColumn(name = "quarto_id")
    private Quarto quarto;

    private LocalDateTime dataEntrada;
    private LocalDateTime dataSaida;

    protected MovimentacaoInternacao() {
        // exigido pelo JPA
    }

    MovimentacaoInternacao(Internacao internacao, Quarto quarto, LocalDateTime dataEntrada) {
        this.internacao = internacao;
        this.quarto = quarto;
        this.dataEntrada = dataEntrada;
    }

    void encerrar(LocalDateTime dataSaida) {
        this.dataSaida = dataSaida.isBefore(dataEntrada) ? dataEntrada : dataSaida;
    }

    public boolean estaEmAndamento() {
        return dataSaida == null;
    }

    public Long getId() {
        return id;
    }

    public Quarto getQuarto() {
        return quarto;
    }

    public LocalDateTime getDataEntrada() {
        return dataEntrada;
    }

    public LocalDateTime getDataSaida() {
        return dataSaida;
    }
}
