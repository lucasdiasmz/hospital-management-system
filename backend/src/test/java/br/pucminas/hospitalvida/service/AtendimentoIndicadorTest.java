package br.pucminas.hospitalvida.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospitalvida.dto.ConsultaRequest;
import br.pucminas.hospitalvida.dto.EmergenciaRequest;
import br.pucminas.hospitalvida.dto.InternacaoRequest;
import br.pucminas.hospitalvida.dto.ProcedimentoRequest;
import br.pucminas.hospitalvida.dto.ProfissionalRequest;
import br.pucminas.hospitalvida.dto.QuartoRequest;
import br.pucminas.hospitalvida.dto.SituacaoRequest;
import br.pucminas.hospitalvida.model.Atendimento;
import br.pucminas.hospitalvida.model.AtendimentoEmergencia;
import br.pucminas.hospitalvida.model.Consulta;
import br.pucminas.hospitalvida.model.ConsultaRotina;
import br.pucminas.hospitalvida.model.Paciente;
import br.pucminas.hospitalvida.model.enums.CategoriaProfissional;
import br.pucminas.hospitalvida.model.enums.Prioridade;
import br.pucminas.hospitalvida.model.enums.SituacaoConsulta;
import br.pucminas.hospitalvida.model.enums.StatusEmergencia;
import br.pucminas.hospitalvida.model.enums.StatusProcedimento;
import br.pucminas.hospitalvida.model.enums.TipoConsulta;
import br.pucminas.hospitalvida.model.enums.TipoCirurgia;
import br.pucminas.hospitalvida.model.enums.TipoQuarto;

@SpringBootTest
@Transactional
class AtendimentoIndicadorTest {

    @Autowired
    private AtendimentoService atendimentoService;

    @Autowired
    private IndicadorService indicadorService;

    @Autowired
    private ConsultaService consultaService;

    @Autowired
    private EmergenciaService emergenciaService;

    @Autowired
    private InternacaoService internacaoService;

    @Autowired
    private ProcedimentoService procedimentoService;

    @Autowired
    private QuartoService quartoService;

    @Autowired
    private PacienteService pacienteService;

    @Autowired
    private ProfissionalService profissionalService;

    private Long pacienteId;
    private Long profissionalId;
    private Long cirurgiaoId;

    @BeforeEach
    void prepararDados() {
        pacienteId = cadastrarPaciente("Paciente Teste", "123.456.789-09");
        profissionalId = profissionalService.cadastrar(new ProfissionalRequest(CategoriaProfissional.CLINICO_GERAL,
                "Dra. Clínica", "CRM IND 1", null, null, null, null, null)).getId();
        cirurgiaoId = profissionalService.cadastrar(new ProfissionalRequest(CategoriaProfissional.CIRURGIAO,
                "Dr. Cirurgião", "CRM IND 2", null, null, null, "Cirurgia geral", "RQE IND 2")).getId();
    }

    @Test
    void filtrosCombinamPacienteProfissionalSituacaoETerminamNoPeriodo() {
        Consulta consulta = new ConsultaRotina(LocalDate.now(), LocalTime.NOON, pacienteService.buscarPorId(pacienteId),
                profissionalService.buscar(profissionalId), "Acompanhamento", null);
        List<Atendimento> atendimentos = List.of(consulta);

        assertEquals(1, FiltroAtendimento.filtrar(atendimentos, FiltroAtendimento.doPaciente(pacienteId)
                .and(FiltroAtendimento.doProfissional(profissionalId))
                .and(FiltroAtendimento.naSituacao(SituacaoConsulta.AGENDADA))
                .and(FiltroAtendimento.noPeriodo(LocalDate.now(), LocalDate.now()))).size());
        assertTrue(FiltroAtendimento.filtrar(atendimentos, FiltroAtendimento.doPaciente(null)
                .and(FiltroAtendimento.noPeriodo(null, null))).contains(consulta));
        assertFalse(FiltroAtendimento.doPaciente(pacienteId + 1).test(consulta));
        assertFalse(FiltroAtendimento.noPeriodo(LocalDate.now().plusDays(1), null).test(consulta));
    }

    @Test
    void situacoesDosAtendimentosIdentificamCadaModalidade() {
        AtendimentoEmergencia emergencia = emergenciaService.registrar(
                new EmergenciaRequest(pacienteId, Prioridade.ALTA, "Dor intensa"));
        var procedimento = procedimentoService.agendar(new ProcedimentoRequest(LocalDate.now().plusDays(1),
                LocalTime.of(8, 0), pacienteId, cirurgiaoId, "Procedimento", TipoCirurgia.ELETIVA, null,
                "Sala IND 1", 60));

        assertTrue(FiltroAtendimento.naSituacao(StatusEmergencia.AGUARDANDO).test(emergencia));
        assertTrue(FiltroAtendimento.naSituacao(StatusProcedimento.AGENDADO).test(procedimento));
        assertFalse(FiltroAtendimento.naSituacao(StatusEmergencia.AGUARDANDO).test(procedimento));
        assertTrue(FiltroAtendimento.naSituacao("aguardando").test(emergencia));
        assertTrue(FiltroAtendimento.naSituacao((String) null).test(procedimento));
        assertEquals(StatusProcedimento.AGENDADO, FiltroAtendimento.situacaoDe(procedimento));
        assertEquals(1, atendimentoService.listar(pacienteId, null, null, null, "AGUARDANDO").size());
        assertEquals("EMERGENCIA",
                atendimentoService.listar(pacienteId, null, null, null, "AGUARDANDO").get(0).getTipo());

        Consulta consulta = agendar(LocalDate.now().plusDays(1), LocalTime.of(10, 0), pacienteId, profissionalId);
        consultaService.alterarSituacao(consulta.getId(), new SituacaoRequest(SituacaoConsulta.CONFIRMADA, null));
        consultaService.alterarSituacao(consulta.getId(), new SituacaoRequest(SituacaoConsulta.EM_ATENDIMENTO, null));
        consultaService.alterarSituacao(consulta.getId(), new SituacaoRequest(SituacaoConsulta.CONCLUIDA, null));
        assertTrue(FiltroAtendimento.naSituacao(SituacaoConsulta.CONCLUIDA).test(consulta));
    }

    @Test
    void ordenaAtendimentosPorDataPacienteEPrioridade() {
        Long outroPacienteId = cadastrarPaciente("Ana Exemplo", "111.444.777-35");
        agendar(LocalDate.now().plusDays(1), LocalTime.of(10, 0), pacienteId, profissionalId);
        agendar(LocalDate.now().plusDays(1), LocalTime.of(8, 0), outroPacienteId, profissionalId);

        List<Atendimento> porData = atendimentoService.listar(null, null, "ROTINA", "data");
        assertEquals(LocalTime.of(8, 0), porData.get(0).getHorario());

        List<Atendimento> porPaciente = atendimentoService.listar(null, null, "ROTINA", "paciente");
        assertEquals("Ana Exemplo", porPaciente.get(0).getPaciente().getNome());

        emergenciaService.registrar(new EmergenciaRequest(pacienteId, Prioridade.BAIXA, "Corte"));
        emergenciaService.registrar(new EmergenciaRequest(pacienteId, Prioridade.CRITICA, "Urgência"));
        List<Atendimento> porPrioridade = atendimentoService.listar(null, null, null, "prioridade");
        assertEquals("EMERGENCIA", porPrioridade.get(0).getTipo());
        assertEquals(Prioridade.CRITICA,
                ((AtendimentoEmergencia) porPrioridade.get(0)).getPrioridade());
    }

    @Test
    void calculaIndicadoresNoPeriodoEQuartos() {
        LocalDate hoje = LocalDate.now();
        Consulta consulta = agendar(hoje.plusDays(1), LocalTime.of(10, 0), pacienteId, profissionalId);
        consultaService.alterarSituacao(consulta.getId(), new SituacaoRequest(SituacaoConsulta.CONFIRMADA, null));
        consultaService.alterarSituacao(consulta.getId(), new SituacaoRequest(SituacaoConsulta.EM_ATENDIMENTO, null));
        consultaService.alterarSituacao(consulta.getId(), new SituacaoRequest(SituacaoConsulta.CONCLUIDA, null));
        emergenciaService.registrar(new EmergenciaRequest(pacienteId, Prioridade.ALTA, "Atendimento imediato"));

        var disponivel = quartoService.cadastrar(new QuartoRequest("IND-101", 1, TipoQuarto.ENFERMARIA, 2));
        var ocupado = quartoService.cadastrar(new QuartoRequest("IND-102", 1, TipoQuarto.ENFERMARIA, 1));
        var parcial = quartoService.cadastrar(new QuartoRequest("IND-103", 1, TipoQuarto.ENFERMARIA, 2));
        var bloqueado = quartoService.cadastrar(new QuartoRequest("IND-104", 1, TipoQuarto.ENFERMARIA, 2));
        quartoService.bloquear(bloqueado.getId());
        internacaoService.internar(new InternacaoRequest(pacienteId, profissionalId, ocupado.getId(), null, "Observação"));
        Long outroPacienteId = cadastrarPaciente("Bruno Exemplo", "111.444.777-35");
        internacaoService.internar(new InternacaoRequest(outroPacienteId, profissionalId, parcial.getId(), null, "Observação"));

        var indicadores = indicadorService.calcular(hoje, hoje.plusDays(1));
        assertEquals(1, indicadores.consultasConcluidas());
        assertEquals(1L, indicadores.atendimentosPorModalidade().get("ROTINA"));
        assertEquals(1L, indicadores.atendimentosPorModalidade().get("EMERGENCIA"));
        // Cada quarto entra em uma só contagem: o parcialmente ocupado conta como disponível, não como ocupado.
        assertEquals(2, indicadores.quartosDisponiveis());
        assertEquals(1, indicadores.quartosOcupados());
        assertEquals(1, indicadores.quartosIndisponiveis());
        assertEquals(4, indicadores.quartosDisponiveis() + indicadores.quartosOcupados()
                + indicadores.quartosIndisponiveis());
        assertEquals(1L, indicadores.quartosPorSituacao().get("PARCIALMENTE_OCUPADO"));
        assertEquals(1L, indicadores.quartosPorSituacao().get("DISPONIVEL"));
        assertTrue(indicadores.atendimentosPorProfissional().containsKey("Dra. Clínica (" + profissionalId + ")"));
        assertTrue(indicadores.atendimentosPorProfissional().containsKey("Sem profissional"));
        assertTrue(disponivel.possuiVaga());
    }

    private Consulta agendar(LocalDate data, LocalTime horario, Long paciente, Long profissional) {
        return consultaService.agendar(new ConsultaRequest(TipoConsulta.ROTINA, data, horario, paciente, profissional,
                "Consulta de teste", null, null, null));
    }

    private Long cadastrarPaciente(String nome, String cpf) {
        Paciente paciente = new Paciente();
        paciente.setNome(nome);
        paciente.setCpf(cpf);
        paciente.setDataNascimento(LocalDate.of(1990, 5, 10));
        paciente.setTelefone("(31) 99999-0000");
        paciente.setEmail(nome.toLowerCase().replace(" ", ".") + "@hospitalvida.com");
        paciente.setEndereco("Rua A, 100");
        return pacienteService.cadastrar(paciente).getId();
    }
}
