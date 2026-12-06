/*
 * Lista de internações ligada à API (Sprint 3, Pessoa 2).
 *   GET   /internacoes?status=            -> preenche a tabela
 *   PATCH /internacoes/{id}/alta          -> registra a alta (libera o leito)
 *   PATCH /internacoes/{id}/transferencia -> troca de quarto
 *   PATCH /internacoes/{id}/cancelar      -> cancela (libera o leito)
 *   GET   /internacoes/{id}/historico     -> quartos por onde o paciente passou
 * A busca por texto filtra a tabela já carregada.
 */

const NOMES_STATUS = { ATIVA: "Ativa", ENCERRADA: "Alta", CANCELADA: "Cancelada" };
const NOMES_TIPO_QUARTO = { ENFERMARIA: "Enfermaria", APARTAMENTO: "Apartamento", UTI: "UTI", ISOLAMENTO: "Isolamento" };

const corpoTabela = document.getElementById("corpoTabela");
const campoBusca = document.getElementById("busca");
const filtroStatus = document.getElementById("filtroStatus");
const mensagem = document.getElementById("mensagem");

let internacoes = [];
let internacaoSelecionada = null;

function mostrarMensagem(texto, sucesso = false) {
  mensagem.textContent = texto;
  mensagem.className = sucesso ? "mensagem mensagem--sucesso" : "mensagem";
  mensagem.hidden = false;
}

/** "2026-12-06T14:30:00" -> "06/12/2026 14:30" */
function formatarDataHora(iso) {
  if (!iso) return "-";
  const [data, hora] = iso.split("T");
  return formatarData(data) + (hora ? " " + formatarHorario(hora) : "");
}

function nomeDoQuarto(quarto) {
  return `${quarto.numero} - ${NOMES_TIPO_QUARTO[quarto.tipo] || quarto.tipo}`;
}

function carregarInternacoes() {
  const status = filtroStatus.value;
  api(status ? "/internacoes?status=" + status : "/internacoes").then(resposta => {
    if (!resposta.ok) {
      corpoTabela.innerHTML = '<tr><td colspan="6" class="vazio">Não foi possível carregar as internações.</td></tr>';
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    internacoes = resposta.dados;
    desenharTabela();
  });
}

function desenharTabela() {
  const termo = campoBusca.value.trim().toLowerCase();
  const visiveis = internacoes.filter(i =>
    i.paciente.nome.toLowerCase().includes(termo) ||
    i.quarto.numero.toLowerCase().includes(termo) ||
    i.profissional.nome.toLowerCase().includes(termo));

  if (visiveis.length === 0) {
    corpoTabela.innerHTML = '<tr><td colspan="6" class="vazio">Nenhuma internação encontrada.</td></tr>';
    return;
  }

  corpoTabela.innerHTML = visiveis.map(i => `
    <tr>
      <td>${escaparHtml(i.paciente.nome)}</td>
      <td>${escaparHtml(nomeDoQuarto(i.quarto))}</td>
      <td>${escaparHtml(i.profissional.nome)}</td>
      <td>${formatarDataHora(i.dataEntrada)}</td>
      <td><span class="selo selo--${i.status.toLowerCase()}">${NOMES_STATUS[i.status]}</span>
          ${i.dataEfetivaAlta ? "<br><small>" + formatarData(i.dataEfetivaAlta) + "</small>" : ""}</td>
      <td class="acoes">${seletorDeAcoes(i)}</td>
    </tr>`).join("");
}

function seletorDeAcoes(internacao) {
  const acoes = internacao.status === "ATIVA"
    ? [["alta", "Dar alta"], ["transferir", "Transferir"], ["cancelar", "Cancelar"], ["historico", "Ver histórico"]]
    : [["historico", "Ver histórico"]];
  const opcoes = acoes.map(([valor, texto]) => `<option value="${valor}">${texto}</option>`).join("");
  return `<select data-id="${internacao.id}" aria-label="Ações da internação">
            <option value="">Ações...</option>${opcoes}
          </select>`;
}

function esconderPaineis() {
  document.querySelectorAll(".painel").forEach(p => { p.hidden = true; });
}

function abrirPainel(id) {
  esconderPaineis();
  const painel = document.getElementById(id);
  painel.hidden = false;
  painel.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

function executarAcao(id, acao) {
  internacaoSelecionada = internacoes.find(i => i.id === Number(id));
  const nome = internacaoSelecionada.paciente.nome;

  if (acao === "alta") {
    document.getElementById("altaPaciente").textContent = nome;
    document.getElementById("dataAlta").value = new Date().toLocaleDateString("sv-SE");
    abrirPainel("painelAlta");
  } else if (acao === "transferir") {
    document.getElementById("transferenciaPaciente").textContent = nome;
    carregarQuartosDestino();
    abrirPainel("painelTransferencia");
  } else if (acao === "cancelar") {
    if (confirm(`Cancelar a internação de ${nome}? O leito será liberado.`)) {
      enviar(`/internacoes/${id}/cancelar`, null, "Internação cancelada e leito liberado.");
    }
  } else if (acao === "historico") {
    mostrarHistorico(id, nome);
  }
}

function carregarQuartosDestino() {
  const select = document.getElementById("quartoDestino");
  select.innerHTML = '<option value="">Carregando...</option>';
  api("/quartos?comVaga=true").then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    const outros = resposta.dados.filter(q => q.id !== internacaoSelecionada.quarto.id);
    select.innerHTML = outros.length === 0
      ? '<option value="">Nenhum quarto com vaga</option>'
      : outros.map(q => `<option value="${q.id}">${escaparHtml(nomeDoQuarto(q))} (${q.ocupacaoAtual}/${q.capacidadeMaxima})</option>`).join("");
  });
}

function mostrarHistorico(id, nome) {
  api(`/internacoes/${id}/historico`).then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    document.getElementById("historicoPaciente").textContent = nome;
    document.getElementById("listaHistorico").innerHTML = resposta.dados.map(m => `
      <li><strong>${escaparHtml(nomeDoQuarto(m.quarto))}</strong>:
          entrada ${formatarDataHora(m.dataEntrada)},
          saída ${m.dataSaida ? formatarDataHora(m.dataSaida) : "<em>ainda no quarto</em>"}</li>`).join("");
    abrirPainel("painelHistorico");
  });
}

/** Faz o PATCH, mostra a resposta e recarrega a tabela. */
function enviar(caminho, corpo, textoSucesso) {
  api(caminho, "PATCH", corpo).then(resposta => {
    if (resposta.ok) {
      esconderPaineis();
      mostrarMensagem(textoSucesso, true);
    } else {
      mostrarMensagem(resposta.dados.mensagem);
    }
    carregarInternacoes();
  });
}

document.getElementById("formAlta").addEventListener("submit", evento => {
  evento.preventDefault();
  enviar(`/internacoes/${internacaoSelecionada.id}/alta`, { dataAlta: document.getElementById("dataAlta").value },
    "Alta registrada. O leito foi liberado.");
});

document.getElementById("formTransferencia").addEventListener("submit", evento => {
  evento.preventDefault();
  const quartoId = document.getElementById("quartoDestino").value;
  if (!quartoId) {
    mostrarMensagem("Escolha um quarto de destino com vaga.");
    return;
  }
  enviar(`/internacoes/${internacaoSelecionada.id}/transferencia`, { quartoId: Number(quartoId) },
    "Paciente transferido. O histórico guarda o quarto anterior.");
});

document.querySelectorAll("[data-fechar]").forEach(botao =>
  botao.addEventListener("click", () => { document.getElementById(botao.dataset.fechar).hidden = true; }));

corpoTabela.addEventListener("change", evento => {
  const select = evento.target;
  if (select.tagName === "SELECT" && select.value) {
    executarAcao(select.dataset.id, select.value);
    select.value = "";
  }
});

campoBusca.addEventListener("input", desenharTabela);
filtroStatus.addEventListener("change", carregarInternacoes);

carregarInternacoes();
