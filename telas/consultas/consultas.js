/*
 * Lista de consultas ligada à API (Sprint 3).
 *   GET   /consultas?situacao=&profissionalId=  -> preenche a tabela (filtros feitos na API)
 *   GET   /profissionais                -> opções do filtro por profissional responsável
 *   PATCH /consultas/{id}/situacao      -> troca a situação pela coluna Ações
 * A busca por texto filtra a tabela já carregada (paciente ou profissional).
 */

const NOMES_SITUACAO = {
  AGENDADA: "Agendada",
  CONFIRMADA: "Confirmada",
  EM_ATENDIMENTO: "Em atendimento",
  CONCLUIDA: "Concluída",
  CANCELADA: "Cancelada",
  NAO_COMPARECEU: "Não compareceu"
};

// Mesmas transições do enum SituacaoConsulta do back-end.
const PROXIMAS_SITUACOES = {
  AGENDADA: ["CONFIRMADA", "CANCELADA", "NAO_COMPARECEU"],
  CONFIRMADA: ["EM_ATENDIMENTO", "CANCELADA", "NAO_COMPARECEU"],
  EM_ATENDIMENTO: ["CONCLUIDA"],
  CONCLUIDA: [],
  CANCELADA: [],
  NAO_COMPARECEU: []
};

const corpoTabela = document.getElementById("corpoTabela");
const campoBusca = document.getElementById("busca");
const filtroSituacao = document.getElementById("filtroSituacao");
const filtroProfissional = document.getElementById("filtroProfissional");
const mensagem = document.getElementById("mensagem");

let consultas = [];

function mostrarMensagem(texto, sucesso = false) {
  mensagem.textContent = texto;
  mensagem.className = sucesso ? "mensagem mensagem--sucesso" : "mensagem";
  mensagem.hidden = false;
}

function carregarConsultas() {
  const filtros = new URLSearchParams();
  if (filtroSituacao.value) filtros.set("situacao", filtroSituacao.value);
  if (filtroProfissional.value) filtros.set("profissionalId", filtroProfissional.value);
  const consulta = filtros.toString();
  api(consulta ? "/consultas?" + consulta : "/consultas").then(resposta => {
    if (!resposta.ok) {
      corpoTabela.innerHTML = '<tr><td colspan="6" class="vazio">Não foi possível carregar as consultas.</td></tr>';
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    consultas = resposta.dados;
    desenharTabela();
  });
}

function desenharTabela() {
  const termo = campoBusca.value.trim().toLowerCase();
  const visiveis = consultas.filter(c =>
    c.paciente.nome.toLowerCase().includes(termo) || c.profissional.nome.toLowerCase().includes(termo));

  if (visiveis.length === 0) {
    corpoTabela.innerHTML = '<tr><td colspan="6" class="vazio">Nenhuma consulta encontrada.</td></tr>';
    return;
  }

  corpoTabela.innerHTML = visiveis.map(c => `
    <tr>
      <td>${escaparHtml(c.paciente.nome)}</td>
      <td>${escaparHtml(c.profissional.nome)}</td>
      <td>${formatarData(c.data)}</td>
      <td>${formatarHorario(c.horario)}</td>
      <td><span class="selo selo--${c.situacao.toLowerCase()}">${NOMES_SITUACAO[c.situacao]}</span></td>
      <td class="acoes">${seletorDeSituacao(c)}</td>
    </tr>`).join("");
}

function seletorDeSituacao(consulta) {
  const proximas = PROXIMAS_SITUACOES[consulta.situacao];
  if (proximas.length === 0) {
    return "-";
  }
  const opcoes = proximas.map(s => `<option value="${s}">${NOMES_SITUACAO[s]}</option>`).join("");
  return `<select data-id="${consulta.id}" aria-label="Mudar situação">
            <option value="">Mudar para...</option>${opcoes}
          </select>`;
}

function alterarSituacao(id, novaSituacao) {
  api(`/consultas/${id}/situacao`, "PATCH", { situacao: novaSituacao }).then(resposta => {
    if (resposta.ok) {
      mostrarMensagem("Situação atualizada para " + NOMES_SITUACAO[novaSituacao] + ".", true);
    } else {
      mostrarMensagem(resposta.dados.mensagem);
    }
    carregarConsultas();
  });
}

corpoTabela.addEventListener("change", evento => {
  const select = evento.target;
  if (select.tagName === "SELECT" && select.value) {
    alterarSituacao(select.dataset.id, select.value);
  }
});

campoBusca.addEventListener("input", desenharTabela);
filtroSituacao.addEventListener("change", carregarConsultas);
filtroProfissional.addEventListener("change", carregarConsultas);

function carregarProfissionais() {
  api("/profissionais?incluirInativos=true").then(resposta => {
    if (!resposta.ok) return;
    filtroProfissional.innerHTML = '<option value="">Todos os profissionais</option>' + resposta.dados
      .map(p => `<option value="${p.id}">${escaparHtml(p.nome)}</option>`).join("");
  });
}

carregarProfissionais();

carregarConsultas();
