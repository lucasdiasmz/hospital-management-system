package br.pucminas.hospitalvida.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.pucminas.hospitalvida.model.Atendimento;
import br.pucminas.hospitalvida.service.AtendimentoService;

@RestController
@RequestMapping("/atendimentos")
public class AtendimentoController {

    private final AtendimentoService service;

    public AtendimentoController(AtendimentoService service) {
        this.service = service;
    }

    @GetMapping
    public List<Atendimento> listar(
            @RequestParam(name = "pacienteId", required = false) Long pacienteId,
            @RequestParam(name = "profissionalId", required = false) Long profissionalId,
            @RequestParam(name = "tipo", required = false) String tipo,
            @RequestParam(name = "ordem", required = false) String ordem,
            @RequestParam(name = "situacao", required = false) String situacao) {
        return service.listar(pacienteId, profissionalId, tipo, ordem, situacao);
    }
}
