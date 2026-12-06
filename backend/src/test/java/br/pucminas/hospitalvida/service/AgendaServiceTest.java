package br.pucminas.hospitalvida.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import br.pucminas.hospitalvida.exception.AtendimentoIndisponivelException;
import br.pucminas.hospitalvida.exception.ProfissionalIncompativelException;
import br.pucminas.hospitalvida.model.AtendimentoEmergencia;
import br.pucminas.hospitalvida.model.Cirurgiao;
import br.pucminas.hospitalvida.model.ConsultaEspecializada;
import br.pucminas.hospitalvida.model.ConsultaRotina;
import br.pucminas.hospitalvida.model.MedicoClinicoGeral;
import br.pucminas.hospitalvida.model.MedicoEspecialista;
import br.pucminas.hospitalvida.model.Paciente;
import br.pucminas.hospitalvida.model.ProcedimentoCirurgico;
import br.pucminas.hospitalvida.model.Profissional;
import br.pucminas.hospitalvida.model.enums.Especialidade;
import br.pucminas.hospitalvida.model.enums.Prioridade;
import br.pucminas.hospitalvida.model.enums.SituacaoConsulta;
import br.pucminas.hospitalvida.model.enums.TipoCirurgia;

/**
 * Sprint 3 — Profissionais e atendimentos: disponibilidade, atendimentos simultâneos,
 * sala cirúrgica e compatibilidade entre profissional e modalidade.
 * Testa as regras sem subir o Spring (a agenda é passada como lista).
 */
class AgendaServiceTest {

    private static final LocalDate AMANHA = LocalDate.now().plusDays(1);
    private static final LocalTime DEZ_HORAS = LocalTime.of(10, 0);

    private final Paciente joao = paciente("João Silva");
    private final Paciente maria = paciente("Maria Oliveira");
    private final MedicoClinicoGeral clinico =
            new MedicoClinicoGeral("Dr. Carlos", "CRM-MG 1001", null, null);
    private final MedicoClinicoGeral outroClinico =
            new MedicoClinicoGeral("Dra. Ana", "CRM-MG 1002", null, null);
    private final MedicoEspecialista cardiologista =
            new MedicoEspecialista("Dra. Beatriz", "CRM-MG 2002", null, null, Especialidade.CARDIOLOGIA);
    private final Cirurgiao cirurgiao =
            new Cirurgiao("Dr. Rafael", "CRM-MG 3003", null, null, "Cirurgia geral", "RQE 1");
    private final Cirurgiao outroCirurgiao =
            new Cirurgiao("Dra. Lúcia", "CRM-MG 3004", null, null, "Ortopedia", "RQE 2");

    private static Paciente paciente(String nome) {
        Paciente p = new Paciente();
        p.setNome(nome);
        return p;
    }

    private ConsultaRotina rotina(Paciente paciente, Profissional medico, LocalTime horario) {
        return new ConsultaRotina(AMANHA, horario, paciente, medico, "Check-up", null);
    }

    private ProcedimentoCirurgico cirurgia(Paciente paciente, Cirurgiao medico, String sala, LocalTime horario) {
        return new ProcedimentoCirurgico(AMANHA, horario, paciente, medico, "Apendicectomia", TipoCirurgia.ELETIVA,
                null, sala, 120);
    }

    // ---------------- Disponibilidade do profissional ----------------

    @Test
    void profissionalNaoPodeTerDoisAtendimentosNoMesmoHorario() {
        ConsultaRotina existente = rotina(joao, clinico, DEZ_HORAS);
        ConsultaRotina nova = rotina(maria, clinico, DEZ_HORAS);

        AtendimentoIndisponivelException e = assertThrows(AtendimentoIndisponivelException.class,
                () -> AgendaService.verificarDisponibilidade(nova, List.of(existente)));
        assertTrue(e.getMessage().contains("Dr. Carlos"));
    }

    @Test
    void horarioQueSobrepoeParcialmenteTambemConflita() {
        ConsultaRotina existente = rotina(joao, clinico, DEZ_HORAS);           // 10:00 às 10:30
        ConsultaRotina nova = rotina(maria, clinico, LocalTime.of(10, 15));    // 10:15 às 10:45

        assertThrows(AtendimentoIndisponivelException.class,
                () -> AgendaService.verificarDisponibilidade(nova, List.of(existente)));
    }

    @Test
    void horariosSeguidosNaoConflitam() {
        ConsultaRotina existente = rotina(joao, clinico, DEZ_HORAS);           // termina 10:30
        ConsultaRotina nova = rotina(maria, clinico, LocalTime.of(10, 30));    // começa 10:30

        assertDoesNotThrow(() -> AgendaService.verificarDisponibilidade(nova, List.of(existente)));
    }

    @Test
    void consultaCanceladaLiberaOHorario() {
        ConsultaRotina cancelada = rotina(joao, clinico, DEZ_HORAS);
        cancelada.alterarSituacao(SituacaoConsulta.CANCELADA);
        ConsultaRotina nova = rotina(maria, clinico, DEZ_HORAS);

        assertDoesNotThrow(() -> AgendaService.verificarDisponibilidade(nova, List.of(cancelada)));
    }

    // ---------------- Atendimentos simultâneos do paciente ----------------

    @Test
    void pacienteNaoPodeTerDoisAtendimentosSimultaneos() {
        ConsultaRotina existente = rotina(joao, clinico, DEZ_HORAS);
        ConsultaRotina nova = rotina(joao, outroClinico, DEZ_HORAS);

        AtendimentoIndisponivelException e = assertThrows(AtendimentoIndisponivelException.class,
                () -> AgendaService.verificarDisponibilidade(nova, List.of(existente)));
        assertTrue(e.getMessage().contains("João Silva"));
    }

    @Test
    void pacienteComCirurgiaNaoPodeMarcarConsultaDuranteOProcedimento() {
        ProcedimentoCirurgico cirurgia = cirurgia(joao, cirurgiao, "Sala 1", DEZ_HORAS);   // 10:00 às 12:00
        ConsultaRotina consulta = rotina(joao, clinico, LocalTime.of(11, 0));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> AgendaService.verificarDisponibilidade(consulta, List.of(cirurgia)));
    }

    @Test
    void emergenciaNaoReservaHorarioNaAgenda() {
        AtendimentoEmergencia emergencia = new AtendimentoEmergencia(joao, Prioridade.ALTA, "Dor no peito");
        ConsultaRotina consulta = rotina(joao, clinico, DEZ_HORAS);

        assertDoesNotThrow(() -> AgendaService.verificarDisponibilidade(consulta, List.of(emergencia)));
    }

    // ---------------- Sala cirúrgica ----------------

    @Test
    void salaCirurgicaNaoPodeSerReservadaDuasVezesNoMesmoPeriodo() {
        ProcedimentoCirurgico existente = cirurgia(joao, cirurgiao, "Sala 1", DEZ_HORAS);
        ProcedimentoCirurgico nova = cirurgia(maria, outroCirurgiao, "sala 1", LocalTime.of(11, 0));

        AtendimentoIndisponivelException e = assertThrows(AtendimentoIndisponivelException.class,
                () -> AgendaService.verificarDisponibilidade(nova, List.of(existente)));
        assertTrue(e.getMessage().contains("sala 1"));
    }

    @Test
    void salasDiferentesNoMesmoHorarioSaoPermitidas() {
        ProcedimentoCirurgico existente = cirurgia(joao, cirurgiao, "Sala 1", DEZ_HORAS);
        ProcedimentoCirurgico nova = cirurgia(maria, outroCirurgiao, "Sala 2", DEZ_HORAS);

        assertDoesNotThrow(() -> AgendaService.verificarDisponibilidade(nova, List.of(existente)));
    }

    @Test
    void cirurgiaCanceladaLiberaASala() {
        ProcedimentoCirurgico cancelada = cirurgia(joao, cirurgiao, "Sala 1", DEZ_HORAS);
        cancelada.cancelar();
        ProcedimentoCirurgico nova = cirurgia(maria, outroCirurgiao, "Sala 1", DEZ_HORAS);

        assertDoesNotThrow(() -> AgendaService.verificarDisponibilidade(nova, List.of(cancelada)));
    }

    @Test
    void salaLiberaDepoisDaDuracaoEstimada() {
        ProcedimentoCirurgico existente = cirurgia(joao, cirurgiao, "Sala 1", DEZ_HORAS);  // até 12:00
        ProcedimentoCirurgico nova = cirurgia(maria, outroCirurgiao, "Sala 1", LocalTime.of(12, 0));

        assertDoesNotThrow(() -> AgendaService.verificarDisponibilidade(nova, List.of(existente)));
    }

    // ---------------- Compatibilidade profissional x modalidade ----------------

    @Test
    void consultaDeRotinaSoComClinicoGeral() {
        assertThrows(ProfissionalIncompativelException.class,
                () -> rotina(joao, cardiologista, DEZ_HORAS).validarRealizacao());
        assertDoesNotThrow(() -> rotina(joao, clinico, DEZ_HORAS).validarRealizacao());
    }

    @Test
    void consultaEspecializadaExigeAEspecialidadeDoProfissional() {
        ConsultaEspecializada ortopedia = new ConsultaEspecializada(AMANHA, DEZ_HORAS, joao, cardiologista,
                "Dor no joelho", null, Especialidade.ORTOPEDIA, null);
        assertThrows(ProfissionalIncompativelException.class, ortopedia::validarRealizacao);

        ConsultaEspecializada cardiologia = new ConsultaEspecializada(AMANHA, DEZ_HORAS, joao, cardiologista,
                "Sopro", null, Especialidade.CARDIOLOGIA, null);
        assertDoesNotThrow(cardiologia::validarRealizacao);
    }

    @Test
    void procedimentoCirurgicoSoComCirurgiao() {
        ProcedimentoCirurgico comClinico = new ProcedimentoCirurgico(AMANHA, DEZ_HORAS, joao, clinico,
                "Apendicectomia", TipoCirurgia.ELETIVA, null, "Sala 1", 60);
        assertThrows(ProfissionalIncompativelException.class, comClinico::validarRealizacao);
    }
}
