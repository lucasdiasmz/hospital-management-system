package br.pucminas.hospitalvida.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.pucminas.hospitalvida.dto.InternacaoRequest;
import br.pucminas.hospitalvida.exception.RecursoNaoEncontradoException;
import br.pucminas.hospitalvida.exception.RegraNegocioException;
import br.pucminas.hospitalvida.model.Internacao;
import br.pucminas.hospitalvida.model.MovimentacaoInternacao;
import br.pucminas.hospitalvida.model.Paciente;
import br.pucminas.hospitalvida.model.enums.StatusInternacao;
import br.pucminas.hospitalvida.repository.InternacaoRepository;
import br.pucminas.hospitalvida.repository.MovimentacaoInternacaoRepository;

@Service
@Transactional
public class InternacaoService {

    private final InternacaoRepository repository;
    private final PacienteService pacienteService;
    private final ProfissionalService profissionalService;
    private final QuartoService quartoService;
    private final MovimentacaoInternacaoRepository movimentacaoRepository;

    public InternacaoService(InternacaoRepository repository, PacienteService pacienteService,
                             ProfissionalService profissionalService, QuartoService quartoService,
                             MovimentacaoInternacaoRepository movimentacaoRepository) {
        this.repository = repository;
        this.movimentacaoRepository = movimentacaoRepository;
        this.pacienteService = pacienteService;
        this.profissionalService = profissionalService;
        this.quartoService = quartoService;
    }

    /** Filtros opcionais: ?status=  ?pacienteId= */
    @Transactional(readOnly = true)
    public List<Internacao> listar(StatusInternacao status, Long pacienteId) {
        Predicate<Internacao> filtro = internacao -> status == null || internacao.getStatus() == status;
        filtro = filtro.and(internacao -> pacienteId == null
                || pacienteId.equals(internacao.getPaciente().getId()));
        return repository.findAll().stream()
                .filter(filtro)
                .sorted(Comparator.comparing(Internacao::getDataEntrada).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public Internacao buscar(Long id) {
        return repository.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Internação", id));
    }

    /** Quartos por onde o paciente passou nesta internação, com data de entrada e saída de cada um. */
    @Transactional(readOnly = true)
    public List<MovimentacaoInternacao> historico(Long id) {
        buscar(id);
        return movimentacaoRepository.findByInternacao_IdOrderByDataEntradaAscIdAsc(id);
    }

    /** Todas as internações do paciente (ativas e encerradas), da mais recente para a mais antiga. */
    @Transactional(readOnly = true)
    public List<Internacao> doPaciente(Long pacienteId) {
        pacienteService.buscarPorId(pacienteId);
        return listar(null, pacienteId);
    }

    public Internacao internar(InternacaoRequest req) {
        exigir(req.pacienteId() != null, "Informe o pacienteId.");
        exigir(req.profissionalId() != null, "Informe o profissionalId.");
        exigir(req.quartoId() != null, "Informe o quartoId.");
        Paciente paciente = pacienteService.buscarPorId(req.pacienteId());
        exigir(!repository.existsByPaciente_IdAndStatus(paciente.getId(), StatusInternacao.ATIVA),
                "O paciente " + paciente.getNome() + " já possui uma internação ativa.");

        Internacao internacao = new Internacao(paciente, profissionalService.buscar(req.profissionalId()),
                quartoService.buscar(req.quartoId()), req.dataPrevistaAlta(), req.observacoes());
        internacao.iniciar();
        return repository.save(internacao);
    }

    /** Se a data não for informada, considera hoje. */
    public Internacao registrarAlta(Long id, LocalDate dataAlta) {
        Internacao internacao = buscar(id);
        internacao.registrarAlta(dataAlta == null ? LocalDate.now() : dataAlta);
        return internacao;
    }

    public Internacao transferir(Long id, Long quartoId) {
        exigir(quartoId != null, "Informe o quartoId de destino.");
        Internacao internacao = buscar(id);
        internacao.transferir(quartoService.buscar(quartoId));
        return internacao;
    }

    public Internacao cancelar(Long id) {
        Internacao internacao = buscar(id);
        internacao.cancelar();
        return internacao;
    }

    private static void exigir(boolean condicao, String mensagem) {
        if (!condicao) {
            throw new RegraNegocioException(mensagem);
        }
    }
}
