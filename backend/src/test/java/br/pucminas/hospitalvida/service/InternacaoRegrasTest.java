package br.pucminas.hospitalvida.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospitalvida.dto.InternacaoRequest;
import br.pucminas.hospitalvida.dto.ProfissionalRequest;
import br.pucminas.hospitalvida.dto.QuartoRequest;
import br.pucminas.hospitalvida.exception.QuartoSemVagasException;
import br.pucminas.hospitalvida.exception.RecursoNaoEncontradoException;
import br.pucminas.hospitalvida.exception.RegraNegocioException;
import br.pucminas.hospitalvida.model.Internacao;
import br.pucminas.hospitalvida.model.MovimentacaoInternacao;
import br.pucminas.hospitalvida.model.Paciente;
import br.pucminas.hospitalvida.model.Quarto;
import br.pucminas.hospitalvida.model.enums.CategoriaProfissional;
import br.pucminas.hospitalvida.model.enums.SituacaoQuarto;
import br.pucminas.hospitalvida.model.enums.StatusInternacao;
import br.pucminas.hospitalvida.model.enums.TipoQuarto;

/**
 * Testes da seção "Internações" do enunciado da Sprint 3 (Pessoa 2).
 * Cada regra tem o caso que deve dar certo e o caso que deve ser impedido.
 */
@SpringBootTest
@Transactional
class InternacaoRegrasTest {

    @Autowired
    InternacaoService internacaoService;

    @Autowired
    QuartoService quartoService;

    @Autowired
    PacienteService pacienteService;

    @Autowired
    ProfissionalService profissionalService;

    private Long ana;
    private Long bruno;
    private Long carla;
    private Long medicoId;

    @BeforeEach
    void cadastrarPessoas() {
        ana = paciente("Ana Souza", "529.982.247-25", "ana@teste.com");
        bruno = paciente("Bruno Lima", "390.533.447-05", "bruno@teste.com");
        carla = paciente("Carla Dias", "123.456.789-09", "carla@teste.com");
        medicoId = profissionalService.cadastrar(new ProfissionalRequest(CategoriaProfissional.CLINICO_GERAL,
                "Dra. Helena", "CRM REG 1", null, null, null, null, null)).getId();
    }

    private Long paciente(String nome, String cpf, String email) {
        Paciente p = new Paciente();
        p.setNome(nome);
        p.setCpf(cpf);
        p.setDataNascimento(LocalDate.of(1985, 3, 20));
        p.setTelefone("(31) 98888-0000");
        p.setEmail(email);
        p.setEndereco("Rua das Flores, 10");
        return pacienteService.cadastrar(p).getId();
    }

    private Quarto quarto(String numero, int capacidade) {
        return quartoService.cadastrar(new QuartoRequest(numero, 2, TipoQuarto.ENFERMARIA, capacidade));
    }

    private Internacao internar(Long pacienteId, Quarto quarto) {
        return internacaoService.internar(new InternacaoRequest(pacienteId, medicoId, quarto.getId(), null, "Observação"));
    }

    // ---- Não internar paciente em quarto sem vaga ----

    @Test
    void internaQuandoOQuartoTemVaga() {
        Quarto quarto = quarto("R-201", 2);

        Internacao internacao = internar(ana, quarto);

        assertEquals(StatusInternacao.ATIVA, internacao.getStatus());
        assertEquals(1, quartoService.buscar(quarto.getId()).getOcupacaoAtual());
        assertEquals(SituacaoQuarto.PARCIALMENTE_OCUPADO, quartoService.buscar(quarto.getId()).getSituacao());
    }

    @Test
    void naoInternaEmQuartoSemVaga() {
        Quarto quarto = quarto("R-202", 1);
        internar(ana, quarto);

        assertThrows(QuartoSemVagasException.class, () -> internar(bruno, quarto));
        assertTrue(internacaoService.doPaciente(bruno).isEmpty(), "Bruno não pode ficar com internação registrada");
    }

    // ---- A quantidade de internados não pode passar da capacidade máxima ----

    @Test
    void preencheOQuartoAteACapacidadeMaxima() {
        Quarto quarto = quarto("R-203", 2);
        internar(ana, quarto);
        internar(bruno, quarto);

        Quarto cheio = quartoService.buscar(quarto.getId());
        assertEquals(2, cheio.getOcupacaoAtual());
        assertEquals(SituacaoQuarto.LOTADO, cheio.getSituacao());
        assertFalse(cheio.possuiVaga());
    }

    @Test
    void ocupacaoNaoPassaDaCapacidadeMaxima() {
        Quarto quarto = quarto("R-204", 2);
        internar(ana, quarto);
        internar(bruno, quarto);

        assertThrows(QuartoSemVagasException.class, () -> internar(carla, quarto));
        assertEquals(2, quartoService.buscar(quarto.getId()).getOcupacaoAtual());
    }

    // ---- A alta atualiza a disponibilidade do quarto ----

    @Test
    void altaLiberaOLeitoParaOutroPaciente() {
        Quarto quarto = quarto("R-205", 1);
        Internacao internacao = internar(ana, quarto);
        assertEquals(SituacaoQuarto.LOTADO, quartoService.buscar(quarto.getId()).getSituacao());

        internacaoService.registrarAlta(internacao.getId(), null);

        Quarto liberado = quartoService.buscar(quarto.getId());
        assertEquals(0, liberado.getOcupacaoAtual());
        assertEquals(SituacaoQuarto.DISPONIVEL, liberado.getSituacao());
        assertTrue(liberado.possuiVaga());
        assertEquals(StatusInternacao.ATIVA, internar(bruno, quarto).getStatus());
    }

    @Test
    void altaRepetidaNaoLiberaOLeitoDuasVezes() {
        Quarto quarto = quarto("R-206", 2);
        Internacao internacao = internar(ana, quarto);
        internar(bruno, quarto);
        internacaoService.registrarAlta(internacao.getId(), null);

        assertThrows(RegraNegocioException.class, () -> internacaoService.registrarAlta(internacao.getId(), null));
        assertEquals(1, quartoService.buscar(quarto.getId()).getOcupacaoAtual());
    }

    // ---- Impedir internações simultâneas para o mesmo paciente ----

    @Test
    void naoPermiteDuasInternacoesAoMesmoTempo() {
        Quarto quarto = quarto("R-207", 4);
        Quarto outro = quarto("R-208", 4);
        internar(ana, quarto);

        RegraNegocioException erro = assertThrows(RegraNegocioException.class, () -> internar(ana, outro));
        assertFalse(erro instanceof QuartoSemVagasException);
        assertEquals(0, quartoService.buscar(outro.getId()).getOcupacaoAtual());
    }

    @Test
    void permiteNovaInternacaoDepoisDaAlta() {
        Quarto quarto = quarto("R-209", 4);
        Internacao primeira = internar(ana, quarto);
        internacaoService.registrarAlta(primeira.getId(), null);

        Internacao segunda = internar(ana, quarto);

        assertEquals(StatusInternacao.ATIVA, segunda.getStatus());
        assertEquals(2, internacaoService.doPaciente(ana).size());
    }

    // ---- QuartoSemVagasException ----

    @Test
    void quartoLotadoLancaQuartoSemVagasException() {
        Quarto quarto = new Quarto("R-210", 1, TipoQuarto.APARTAMENTO, 1);
        quarto.ocupar();

        QuartoSemVagasException erro = assertThrows(QuartoSemVagasException.class, quarto::ocupar);
        assertInstanceOf(RegraNegocioException.class, erro, "Precisa herdar de RegraNegocioException para virar 422");
        assertTrue(erro.getMessage().contains("R-210"));
        assertEquals(1, quarto.getOcupacaoAtual());
    }

    @Test
    void transferenciaParaQuartoLotadoLancaQuartoSemVagasEMantemOQuarto() {
        Quarto origem = quarto("R-211", 2);
        Quarto lotado = quarto("R-212", 1);
        Internacao internacao = internar(ana, origem);
        internar(bruno, lotado);

        assertThrows(QuartoSemVagasException.class, () -> internacaoService.transferir(internacao.getId(), lotado.getId()));
        assertEquals(origem.getId(), internacaoService.buscar(internacao.getId()).getQuarto().getId());
        assertEquals(1, internacaoService.historico(internacao.getId()).size());
    }

    // ---- Histórico das internações ----

    @Test
    void historicoGuardaOsQuartosComEntradaESaida() {
        Quarto origem = quarto("R-213", 2);
        Quarto destino = quarto("R-214", 2);
        Internacao internacao = internar(ana, origem);

        internacaoService.transferir(internacao.getId(), destino.getId());
        internacaoService.registrarAlta(internacao.getId(), null);

        List<MovimentacaoInternacao> historico = internacaoService.historico(internacao.getId());
        assertEquals(2, historico.size());
        assertEquals("R-213", historico.get(0).getQuarto().getNumero());
        assertEquals("R-214", historico.get(1).getQuarto().getNumero());
        assertNotNull(historico.get(0).getDataEntrada());
        assertNotNull(historico.get(0).getDataSaida());
        assertNotNull(historico.get(1).getDataSaida(), "A alta fecha a última movimentação");
    }

    @Test
    void internacaoAtivaTemMovimentacaoEmAndamento() {
        Internacao internacao = internar(ana, quarto("R-215", 2));

        List<MovimentacaoInternacao> historico = internacaoService.historico(internacao.getId());
        assertEquals(1, historico.size());
        assertNull(historico.get(0).getDataSaida());
    }

    @Test
    void historicoDeInternacaoOuPacienteInexistenteDa404() {
        assertThrows(RecursoNaoEncontradoException.class, () -> internacaoService.historico(999_999L));
        assertThrows(RecursoNaoEncontradoException.class, () -> internacaoService.doPaciente(999_999L));
    }
}
