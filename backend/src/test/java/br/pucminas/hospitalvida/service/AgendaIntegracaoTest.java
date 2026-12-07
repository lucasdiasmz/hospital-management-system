package br.pucminas.hospitalvida.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospitalvida.dto.ConsultaRequest;
import br.pucminas.hospitalvida.dto.ProcedimentoRequest;
import br.pucminas.hospitalvida.dto.ProfissionalRequest;
import br.pucminas.hospitalvida.exception.AtendimentoIndisponivelException;
import br.pucminas.hospitalvida.exception.ProfissionalIncompativelException;
import br.pucminas.hospitalvida.exception.RegraNegocioException;
import br.pucminas.hospitalvida.model.Paciente;
import br.pucminas.hospitalvida.model.enums.CategoriaProfissional;
import br.pucminas.hospitalvida.model.enums.Especialidade;
import br.pucminas.hospitalvida.model.enums.TipoCirurgia;
import br.pucminas.hospitalvida.model.enums.TipoConsulta;

/** Sprint 3: as regras da agenda valendo de ponta a ponta, com o banco (H2) e os services. */
@SpringBootTest
@Transactional
class AgendaIntegracaoTest {

    private static final LocalDate AMANHA = LocalDate.now().plusDays(1);
    private static final LocalTime DEZ_HORAS = LocalTime.of(10, 0);

    @Autowired
    ConsultaService consultaService;

    @Autowired
    ProcedimentoService procedimentoService;

    @Autowired
    PacienteService pacienteService;

    @Autowired
    ProfissionalService profissionalService;

    private Long joaoId;
    private Long mariaId;
    private Long clinicoId;
    private Long cirurgiaoId;
    private Long outroCirurgiaoId;

    @BeforeEach
    void cadastrar() {
        joaoId = paciente("João Agenda", "111.444.777-35");
        mariaId = paciente("Maria Agenda", "529.982.247-25");
        clinicoId = profissional(CategoriaProfissional.CLINICO_GERAL, "Dr. Carlos", "CRM AGENDA 1");
        cirurgiaoId = profissional(CategoriaProfissional.CIRURGIAO, "Dr. Rafael", "CRM AGENDA 2");
        outroCirurgiaoId = profissional(CategoriaProfissional.CIRURGIAO, "Dra. Lúcia", "CRM AGENDA 3");
    }

    private Long paciente(String nome, String cpf) {
        Paciente p = new Paciente();
        p.setNome(nome);
        p.setCpf(cpf);
        p.setDataNascimento(LocalDate.of(1990, 1, 1));
        p.setTelefone("(31) 99999-0000");
        p.setEmail("agenda@hospitalvida.com");
        p.setEndereco("Rua A, 100");
        return pacienteService.cadastrar(p).getId();
    }

    private Long profissional(CategoriaProfissional categoria, String nome, String registro) {
        boolean cirurgiao = categoria == CategoriaProfissional.CIRURGIAO;
        return profissionalService.cadastrar(new ProfissionalRequest(categoria, nome, registro, null, null, null,
                cirurgiao ? "Cirurgia geral" : null, cirurgiao ? "RQE " + registro : null)).getId();
    }

    private ConsultaRequest rotina(Long pacienteId, LocalTime horario) {
        return new ConsultaRequest(TipoConsulta.ROTINA, AMANHA, horario, pacienteId, clinicoId, "Check-up",
                null, null, null);
    }

    private ProcedimentoRequest cirurgia(Long pacienteId, Long medicoId, String sala) {
        return new ProcedimentoRequest(AMANHA, DEZ_HORAS, pacienteId, medicoId, "Apendicectomia",
                TipoCirurgia.ELETIVA, null, sala, 120);
    }

    @Test
    void naoAgendaDuasConsultasDoMesmoMedicoNoMesmoHorario() {
        consultaService.agendar(rotina(joaoId, DEZ_HORAS));
        assertThrows(AtendimentoIndisponivelException.class, () -> consultaService.agendar(rotina(mariaId, DEZ_HORAS)));
        assertDoesNotThrow(() -> consultaService.agendar(rotina(mariaId, LocalTime.of(10, 30))));
    }

    @Test
    void naoAgendaCirurgiaNaSalaJaReservada() {
        procedimentoService.agendar(cirurgia(joaoId, cirurgiaoId, "Sala 1"));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> procedimentoService.agendar(cirurgia(mariaId, outroCirurgiaoId, "Sala 1")));
        assertDoesNotThrow(() -> procedimentoService.agendar(cirurgia(mariaId, outroCirurgiaoId, "Sala 2")));
    }

    @Test
    void pacienteEmCirurgiaNaoTemConsultaNoMesmoPeriodo() {
        procedimentoService.agendar(cirurgia(joaoId, cirurgiaoId, "Sala 1"));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendar(rotina(joaoId, LocalTime.of(11, 0))));
    }

    @Test
    void procedimentoDeMaisDeUmDiaBloqueiaAReservaPosteriorDaMesmaSala() {
        procedimentoService.agendar(new ProcedimentoRequest(AMANHA, DEZ_HORAS, joaoId, cirurgiaoId,
                "Procedimento prolongado", TipoCirurgia.ELETIVA, null, "Sala 1", 6_000));

        ProcedimentoRequest posterior = new ProcedimentoRequest(AMANHA.plusDays(2), DEZ_HORAS, mariaId,
                outroCirurgiaoId, "Outro procedimento", TipoCirurgia.ELETIVA, null, "Sala 1", 120);
        assertThrows(AtendimentoIndisponivelException.class, () -> procedimentoService.agendar(posterior));
    }

    @Test
    void recusaProfissionalIncompativelEExigeSala() {
        assertThrows(ProfissionalIncompativelException.class,
                () -> procedimentoService.agendar(cirurgia(joaoId, clinicoId, "Sala 1")));
        assertThrows(ProfissionalIncompativelException.class, () -> consultaService.agendar(
                new ConsultaRequest(TipoConsulta.ESPECIALIZADA, AMANHA, DEZ_HORAS, joaoId, clinicoId, "Sopro",
                        null, Especialidade.CARDIOLOGIA, null)));
        assertThrows(RegraNegocioException.class,
                () -> procedimentoService.agendar(cirurgia(joaoId, cirurgiaoId, " ")));
    }
}
