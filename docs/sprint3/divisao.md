# Sprint 3 — Divisão do trabalho

Última sprint do Hospital Vida. O enunciado pede quatro coisas: as **novas regras de negócio**, **exceções personalizadas**, **testes unitários com JUnit** e o **sistema integrado** (front chamando a API, que salva no banco). Também é obrigatório usar **interfaces funcionais** (`Predicate`, `Comparator`, `Function`, `BiPredicate`…) nos filtros, ordenações e indicadores, em vez de um método novo para cada critério.

A divisão segue o mesmo esquema da Sprint 2: **uma branch por pessoa e merge na `main` com revisão**. Cada parte inclui as regras, a exceção dela, os testes dela e as telas dela ligadas na API.

| Parte | Quem | Branch | Tema |
|---|---|---|---|
| 1 | Daniell | `daniell` | Agenda: disponibilidade, conflitos de horário e compatibilidade |
| 2 | Lucas | `lucas` | Internações, quartos e banco de dados persistente |
| 3 | João | `origin/joao` | Consultas com filtros, ordenação e indicadores gerenciais |

> Ordem de merge sugerida: **1 → 2 → 3**. A Parte 3 usa o `AtendimentoRepository` criado na Parte 1.

---

## Base comum (já está na branch da Parte 1)

- `telas/api.js`: função `api(caminho, metodo, corpo)` que chama a API em `http://localhost:8080` e devolve `{ ok, status, dados }`. Quando dá erro, `dados.mensagem` já vem com o texto da API. **Todas as telas usam esse arquivo**: é só colocar `<script src="../api.js"></script>` antes do JS da tela. Ele também tem `formatarData`, `formatarHorario` e `escaparHtml`.
- As exceções novas **herdam de `RegraNegocioException`**, então o `GlobalExceptionHandler` já devolve **422** com a mensagem, sem mudar o handler.
- `repository/AtendimentoRepository`: enxerga consultas, emergências e procedimentos juntos (mesma tabela).

---

## Parte 1 — Daniell: Agenda e atendimentos

**Regras do enunciado (Controle de disponibilidade e agendamentos)**
- Profissional não pode ter dois atendimentos no mesmo horário.
- Paciente não pode ter dois atendimentos simultâneos.
- Procedimento cirúrgico não pode usar uma sala que já está reservada no mesmo período.
- Atendimento especializado precisa respeitar a especialidade do profissional.

**Exceções:** `AtendimentoIndisponivelException` e `ProfissionalIncompativelException`.

**Testes (seção "Profissionais e atendimentos"):** compatibilidade profissional × modalidade, disponibilidade do profissional, atendimentos simultâneos, sala cirúrgica.

**Telas:** lista de consultas e agendamento de consulta ligados à API.

Detalhes do que foi feito estão no fim deste arquivo.

---

## Parte 2 — Lucas: Internações, quartos e banco

**Regras do enunciado (Controle de internações e ocupação)**
- Não internar paciente em quarto sem vaga.
- A quantidade de internados não pode passar da capacidade máxima do quarto.
- A alta atualiza a disponibilidade do quarto.
- Manter o histórico das internações (data de entrada, data de saída e quarto).
- Impedir internações simultâneas para o mesmo paciente.

Boa parte já existe (`Quarto.ocupar()`, `Quarto.liberar()`, `InternacaoService.internar()`). O que falta:

1. Criar `exception/QuartoSemVagasException` (herdando de `RegraNegocioException`) e lançar ela em `Quarto.ocupar()` quando o quarto estiver lotado, no lugar da `RegraNegocioException` genérica.
2. Histórico: hoje a transferência troca o quarto e perde o anterior. Guardar o histórico (ex.: entidade `MovimentacaoInternacao` com quarto, entrada e saída) e expor em `GET /internacoes/{id}/historico` e `GET /pacientes/{id}/internacoes`.
3. **Banco persistente:** hoje o H2 é em memória (`jdbc:h2:mem`) e os dados somem quando a API para. Trocar no `application.properties` para arquivo (`jdbc:h2:file:./data/hospitalvida` com `ddl-auto=update`) e colocar `data/` no `.gitignore`. Os testes continuam em memória (criar `src/test/resources/application.properties`).
4. Testes JUnit (seção "Internações"): vaga disponível, capacidade máxima, alta atualizando a disponibilidade, internação simultânea, e `QuartoSemVagasException` sendo lançada.
5. Ligar na API as telas `telas/internacoes/` (lista e nova internação), `telas/quartos/` e `telas/pacientes/` (lista e cadastro), usando o `api.js`.

---

## Parte 3 — João: Consultas, filtros e indicadores

**Regras do enunciado (Consulta e filtragem + Indicadores gerenciais)**
- Consultar atendimentos de um paciente.
- Filtrar consultas por profissional responsável.
- Filtrar atendimentos por situação.
- Consultar quartos disponíveis para internação.
- Ordenar a fila de emergência pela prioridade.
- Indicadores: consultas realizadas em um período, atendimentos por modalidade, quartos disponíveis e ocupados, atendimentos por profissional.

**Uso obrigatório de interfaces funcionais.** Sugestão de estrutura:

1. `service/FiltroAtendimento`: métodos que devolvem `Predicate<Atendimento>` (`doPaciente(id)`, `doProfissional(id)`, `naSituacao(...)`, `noPeriodo(inicio, fim)`) e um método genérico `filtrar(List<T>, Predicate<T>)`. Os `listar(...)` de `ConsultaService`, `ProcedimentoService` e `InternacaoService` passam a montar o filtro com `.and(...)` em vez de um `.filter` para cada parâmetro.
2. `GET /atendimentos?pacienteId=&profissionalId=&tipo=&ordem=` usando o `AtendimentoRepository` da Parte 1 (todas as modalidades juntas). A ordenação recebe um `Comparator` escolhido pelo parâmetro `ordem` (data, paciente, prioridade).
3. Quartos disponíveis: já existe `GET /quartos?comVaga=true`. Refatorar o `QuartoService.listar(...)` para montar o filtro com `Predicate<Quarto>` (`Quarto::possuiVaga`, por tipo, por situação).
4. Fila de emergência: o `Comparator` por prioridade já existe em `EmergenciaService.ORDEM_DA_FILA`; expor como opção de ordenação do item 2.
5. `service/IndicadorService` + `GET /indicadores?inicio=&fim=`, usando `Function` e `Collectors.groupingBy(..., counting())`: consultas concluídas no período, atendimentos por modalidade (`Atendimento::getTipo`), quartos disponíveis × ocupados, atendimentos por profissional.
6. Testes JUnit: filtros, ordenação, indicadores e a seção **"Situações dos atendimentos"** do enunciado.
7. Ligar na API as telas `telas/inicio/dashboard.html` (indicadores) e `telas/historico/` (atendimentos do paciente), usando o `api.js`.

> Para não dar conflito com a Parte 1 no `ConsultaService`, mexa só no método `listar(...)` e coloque o resto em classes novas.

---

## Checklist final (antes de entregar)

- [ ] As três branches mergeadas na `main`.
- [ ] `mvn test` passando na `main`.
- [ ] API rodando (`mvn spring-boot:run`) e as telas abertas pelo Live Server funcionando sem dados fixos no HTML.
- [ ] Diagrama de classes (`backend/docs/diagrama-classes.md`) com as exceções novas, `AgendaService`, `IndicadorService` e o histórico de internações.
- [ ] Link do repositório enviado no Canvas (Sprint 3).

---

## Parte 1 — o que foi feito (Daniell)

**Exceções** (`exception/`)
- `AtendimentoIndisponivelException`: horário ocupado (profissional, paciente ou sala).
- `ProfissionalIncompativelException`: profissional que não pode realizar a modalidade. Agora é ela que `ConsultaRotina`, `ConsultaEspecializada` e `ProcedimentoCirurgico` lançam no `validarRealizacao()`.

**Agenda no modelo** (`model/Atendimento`)
- `getInicio()`, `getFim()` e `getDuracaoMinutos()` (30 min por padrão).
- `ocupaAgenda()`: cada modalidade decide se ainda segura o horário. Consulta cancelada ou com falta libera; procedimento cancelado ou concluído libera; emergência não reserva horário (o horário é o da chegada).
- `conflitaCom(outro)`: os períodos `[início, fim)` se sobrepõem. Horários seguidos (10:00–10:30 e 10:30–11:00) **não** conflitam.

**Sala cirúrgica** (`model/ProcedimentoCirurgico`)
- Campos novos `salaCirurgica` e `duracaoEstimadaMinutos` (padrão 120).
- `POST /consultas/procedimentos` agora exige `salaCirurgica` e aceita `duracaoEstimadaMinutos`:

```json
{ "data": "2026-12-15", "horario": "08:00", "pacienteId": 1, "cirurgiaoId": 3,
  "descricao": "Apendicectomia", "tipoCirurgia": "ELETIVA", "salaCirurgica": "Sala 1", "duracaoEstimadaMinutos": 90 }
```

**`service/AgendaService`**
- `verificarDisponibilidade(atendimento)`: chamado por `ConsultaService.agendar`, `ConsultaService.reagendar` e `ProcedimentoService.agendar` antes do `save`.
- Cada regra é um `RegraConflito(BiPredicate, BiFunction)` dentro da lista `REGRAS` (`MESMO_PROFISSIONAL`, `MESMO_PACIENTE`, `MESMA_SALA`). Para uma regra nova, é só acrescentar um item na lista.

**Testes**
- `AgendaServiceTest` (sem Spring, 14 testes): conflito do profissional, sobreposição parcial, horários seguidos, consulta cancelada liberando horário, paciente simultâneo, paciente em cirurgia, emergência, sala ocupada, salas diferentes, cirurgia cancelada liberando sala, duração da cirurgia e compatibilidade das três modalidades.
- `AgendaIntegracaoTest` (`@SpringBootTest`): as mesmas regras passando pelos services e pelo banco.

**Telas**
- `telas/consultas/consultas.html` + `consultas.js`: lista vinda de `GET /consultas`, busca por paciente/profissional, filtro por situação e troca de situação na coluna Ações (só mostra as transições permitidas).
- `telas/consultas/novaConsulta/` + `novaConsulta.js`: pacientes e profissionais vindos da API, tipo Rotina/Especializada (o select de profissional só mostra quem é compatível) e a mensagem de erro da API (ex.: horário ocupado) aparece no topo do formulário.
