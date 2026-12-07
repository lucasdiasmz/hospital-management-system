"use strict";

const $ = selector => document.querySelector(selector);

function dataLocal(data) {
  const ano = data.getFullYear();
  const mes = String(data.getMonth() + 1).padStart(2, "0");
  const dia = String(data.getDate()).padStart(2, "0");
  return `${ano}-${mes}-${dia}`;
}

function atualizarLista(selector, dados) {
  const itens = Object.entries(dados || {}).sort(([a], [b]) => a.localeCompare(b, "pt-BR"));
  $(selector).innerHTML = itens.length
    ? itens.map(([nome, quantidade]) =>
      `<li>${escaparHtml(nome)}: ${escaparHtml(quantidade)}</li>`).join("")
    : "<li>Nenhum atendimento no período.</li>";
}

function exibirErro(mensagem) {
  const elemento = $("#mensagemIndicadores");
  elemento.textContent = mensagem;
  elemento.hidden = false;
}

function quantidade(mapa, chave) {
  return (mapa && mapa[chave]) || 0;
}

async function carregarIndicadores() {
  const inicio = $("#inicioPeriodo").value;
  const fim = $("#fimPeriodo").value;
  $("#mensagemIndicadores").hidden = true;
  if (!inicio || !fim) {
    exibirErro("Informe as datas de início e fim do período.");
    return;
  }
  if (inicio > fim) {
    exibirErro("A data de início não pode ser posterior à data de fim.");
    return;
  }
  $("#periodoIndicadores").textContent = `Indicadores de ${formatarData(inicio)} a ${formatarData(fim)}`;

  const resposta = await api(`/indicadores?inicio=${inicio}&fim=${fim}`);
  if (!resposta.ok) {
    exibirErro(resposta.dados?.mensagem || "Não foi possível carregar os indicadores.");
    return;
  }
  const indicadores = resposta.dados;
  $("#consultasConcluidas").textContent = indicadores.consultasConcluidas;
  $("#quartosOcupados").textContent = indicadores.quartosOcupados;
  $("#quartosDisponiveis").textContent = indicadores.quartosDisponiveis;
  const porSituacao = indicadores.quartosPorSituacao;
  $("#quartosDetalhe").textContent =
    `${quantidade(porSituacao, "DISPONIVEL")} vazio(s), ${quantidade(porSituacao, "PARCIALMENTE_OCUPADO")} `
    + `parcialmente ocupado(s), ${indicadores.quartosIndisponiveis} bloqueado(s)`;
  atualizarLista("#atendimentosPorModalidade", indicadores.atendimentosPorModalidade);
  atualizarLista("#atendimentosPorProfissional", indicadores.atendimentosPorProfissional);
}

async function carregarTotais() {
  const [resPacientes, resProfissionais, resInternacoes] = await Promise.all([
    api("/pacientes"), api("/profissionais"), api("/internacoes?status=ATIVA")
  ]);
  if (resPacientes.ok) $("#totalPacientes").textContent = resPacientes.dados.length;
  if (resProfissionais.ok) $("#totalProfissionais").textContent = resProfissionais.dados.length;
  if (resInternacoes.ok) $("#internacoesAtivas").textContent = resInternacoes.dados.length;

  const falhas = [resPacientes, resProfissionais, resInternacoes].filter(resposta => !resposta.ok);
  if (falhas.length) {
    exibirErro(falhas.map(resposta => resposta.dados?.mensagem || "Falha ao carregar dados do dashboard.")
      .join(" "));
  }
}

// Período padrão: do dia 1º do mês até hoje.
const hoje = new Date();
$("#inicioPeriodo").value = dataLocal(new Date(hoje.getFullYear(), hoje.getMonth(), 1));
$("#fimPeriodo").value = dataLocal(hoje);
$("#formPeriodo").addEventListener("submit", event => {
  event.preventDefault();
  carregarIndicadores();
});

carregarIndicadores();
carregarTotais();
