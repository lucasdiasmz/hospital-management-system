package br.pucminas.hospitalvida.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospitalvida.dto.HistoricoPacienteResponse;
import br.pucminas.hospitalvida.dto.InternacaoRequest;
import br.pucminas.hospitalvida.dto.ProfissionalRequest;
import br.pucminas.hospitalvida.dto.QuartoRequest;
import br.pucminas.hospitalvida.exception.RecursoNaoEncontradoException;
import br.pucminas.hospitalvida.model.Paciente;
import br.pucminas.hospitalvida.model.Profissional;
import br.pucminas.hospitalvida.model.enums.CategoriaProfissional;
import br.pucminas.hospitalvida.model.enums.Especialidade;
import br.pucminas.hospitalvida.model.enums.TipoQuarto;

@SpringBootTest
@Transactional
class HistoricoPacienteServiceTest {

    @Autowired
    HistoricoPacienteService historicoService;

    @Autowired
    PacienteService pacienteService;

    @Autowired
    ProfissionalService profissionalService;

    @Autowired
    QuartoService quartoService;

    @Autowired
    InternacaoService internacaoService;

    private Paciente paciente() {
        Paciente paciente = new Paciente();
        paciente.setNome("Teste Histórico");
        paciente.setCpf("529.982.247-25");
        paciente.setDataNascimento(LocalDate.of(1985, 3, 2));
        paciente.setTelefone("(31) 98888-0000");
        paciente.setEmail("historico@hospitalvida.com");
        paciente.setEndereco("Rua B, 200");
        return pacienteService.cadastrar(paciente);
    }

    @Test
    void historicoReuneInternacoesEObservacoes() {
        Long pacienteId = paciente().getId();
        Long clinicoId = profissionalService.cadastrar(new ProfissionalRequest(CategoriaProfissional.CLINICO_GERAL,
                "Dra. Helena", "CRM HIST 1", null, null, null, null, null)).getId();
        Long quartoId = quartoService.cadastrar(new QuartoRequest("H-101", 1, TipoQuarto.ENFERMARIA, 2)).getId();
        internacaoService.internar(new InternacaoRequest(pacienteId, clinicoId, quartoId, null, "Pneumonia"));

        HistoricoPacienteResponse historico = historicoService.doPaciente(pacienteId);

        assertEquals(pacienteId, historico.paciente().getId());
        assertEquals(1, historico.internacoes().size());
        assertTrue(historico.atendimentos().isEmpty());
        assertTrue(historico.observacoes().contains("Pneumonia"));
    }

    @Test
    void historicoDePacienteInexistenteDa404() {
        assertThrows(RecursoNaoEncontradoException.class, () -> historicoService.doPaciente(999_999L));
    }

    @Test
    void todoProfissionalTemAreaDeAtuacao() {
        Profissional clinico = profissionalService.cadastrar(new ProfissionalRequest(CategoriaProfissional.CLINICO_GERAL,
                "Dr. A", "CRM HIST 2", null, null, null, null, null));
        Profissional especialista = profissionalService.cadastrar(new ProfissionalRequest(
                CategoriaProfissional.ESPECIALISTA, "Dr. B", "CRM HIST 3", null, null, Especialidade.CARDIOLOGIA,
                null, null));
        Profissional cirurgiao = profissionalService.cadastrar(new ProfissionalRequest(CategoriaProfissional.CIRURGIAO,
                "Dr. C", "CRM HIST 4", null, null, null, "Cirurgia geral", "RQE 9"));

        assertEquals("Clínica geral", clinico.getAreaAtuacao());
        assertEquals("CARDIOLOGIA", especialista.getAreaAtuacao());
        assertEquals("Cirurgia geral", cirurgiao.getAreaAtuacao());
    }
}
