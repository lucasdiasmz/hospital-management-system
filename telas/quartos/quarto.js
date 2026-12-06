/*
 * Lista de quartos ligada à API (Sprint 3, Pessoa 2).
 *   GET    /quartos?situacao=&tipo=     -> preenche a tabela
 *   POST   /quartos                     -> cadastra (painel "Novo Quarto")
 *   PATCH  /quartos/{id}/bloquear       -> bloqueia (só quarto vazio)
 *   PATCH  /quartos/{id}/desbloquear
 *   DELETE /quartos/{id}                -> só quarto sem internações
 * A ocupação e a situação vêm do back-end e mudam sozinhas a cada internação e alta.
 */

const NOMES_SITUACAO = {
  DISPONIVEL: "Disponível",
  PARCIALMENTE_OCUPADO: "Parcialmente ocupado",
  LOTADO: "Lotado",
  INDISPONIVEL: "Bloqueado"
};
const NOMES_TIPO = { ENFERMARIA: "Enfermaria", APARTAMENTO: "Apartamento", UTI: "UTI", ISOLAMENTO: "Isolamento" };

const corpoTabela = document.getElementById("corpoTabela");
const campoBusca = document.getElementById("busca");
const filtroSituacao = document.getElementById("filtroSituacao");
const filtroTipo = document.getElementById("filtroTipo");
const painelNovo = document.getElementById("painelNovoQuarto");
const formQuarto = document.getElementById("formQuarto");
const mensagem = document.getElementById("mensagem");

let quartos = [];

function mostrarMensagem(texto, sucesso = false) {
  mensagem.textContent = texto;
  mensagem.className = sucesso ? "mensagem mensagem--sucesso" : "mensagem";
  mensagem.hidden = false;
}

function carregarQuartos() {
  const filtros = new URLSearchParams();
  if (filtroSituacao.value) filtros.set("situacao", filtroSituacao.value);
  if (filtroTipo.value) filtros.set("tipo", filtroTipo.value);
  const consulta = filtros.toString();
  api(consulta ? "/quartos?" + consulta : "/quartos").then(resposta => {
    if (!resposta.ok) {
      corpoTabela.innerHTML = '<tr><td colspan="6" class="vazio">Não foi possível carregar os quartos.</td></tr>';
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    quartos = resposta.dados;
    desenharTabela();
  });
}

function desenharTabela() {
  const termo = campoBusca.value.trim().toLowerCase();
  const visiveis = quartos.filter(q => q.numero.toLowerCase().includes(termo) || String(q.andar).includes(termo));

  if (visiveis.length === 0) {
    corpoTabela.innerHTML = '<tr><td colspan="6" class="vazio">Nenhum quarto encontrado.</td></tr>';
    return;
  }

  corpoTabela.innerHTML = visiveis.map(q => `
    <tr>
      <td>${escaparHtml(q.numero)}</td>
      <td>${q.andar}º</td>
      <td>${NOMES_TIPO[q.tipo]}</td>
      <td>${q.ocupacaoAtual}/${q.capacidadeMaxima}</td>
      <td><span class="selo selo--${q.situacao.toLowerCase()}">${NOMES_SITUACAO[q.situacao]}</span></td>
      <td class="acoes">${seletorDeAcoes(q)}</td>
    </tr>`).join("");
}

function seletorDeAcoes(quarto) {
  const acoes = quarto.situacao === "INDISPONIVEL"
    ? [["desbloquear", "Desbloquear"], ["excluir", "Excluir"]]
    : [["bloquear", "Bloquear"], ["excluir", "Excluir"]];
  const opcoes = acoes.map(([valor, texto]) => `<option value="${valor}">${texto}</option>`).join("");
  return `<select data-id="${quarto.id}" aria-label="Ações do quarto ${escaparHtml(quarto.numero)}">
            <option value="">Ações...</option>${opcoes}
          </select>`;
}

function executarAcao(id, acao) {
  const quarto = quartos.find(q => q.id === Number(id));
  let pedido;
  if (acao === "excluir") {
    if (!confirm(`Excluir o quarto ${quarto.numero}?`)) return;
    pedido = api(`/quartos/${id}`, "DELETE");
  } else {
    pedido = api(`/quartos/${id}/${acao}`, "PATCH");
  }
  pedido.then(resposta => {
    if (resposta.ok) {
      const feito = { bloquear: "bloqueado", desbloquear: "desbloqueado", excluir: "excluído" }[acao];
      mostrarMensagem(`Quarto ${quarto.numero} ${feito}.`, true);
    } else {
      mostrarMensagem(resposta.dados.mensagem);
    }
    carregarQuartos();
  });
}

formQuarto.addEventListener("submit", evento => {
  evento.preventDefault();
  const quarto = {
    numero: document.getElementById("numero").value,
    andar: Number(document.getElementById("andar").value),
    tipo: document.getElementById("tipo").value,
    capacidadeMaxima: Number(document.getElementById("capacidade").value)
  };
  api("/quartos", "POST", quarto).then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    mostrarMensagem(`Quarto ${resposta.dados.numero} cadastrado.`, true);
    formQuarto.reset();
    painelNovo.hidden = true;
    carregarQuartos();
  });
});

document.getElementById("btnNovoQuarto").addEventListener("click", () => {
  painelNovo.hidden = !painelNovo.hidden;
  if (!painelNovo.hidden) document.getElementById("numero").focus();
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
filtroSituacao.addEventListener("change", carregarQuartos);
filtroTipo.addEventListener("change", carregarQuartos);

carregarQuartos();
