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

async function carregarDashboard() {
  const hoje = new Date();
  const inicio = new Date(hoje.getFullYear(), hoje.getMonth(), 1);
  $("#periodoIndicadores").textContent =
    `Indicadores de ${formatarData(dataLocal(inicio))} a ${formatarData(dataLocal(hoje))}`;

  const consultas = api(`/indicadores?inicio=${dataLocal(inicio)}&fim=${dataLocal(hoje)}`);
  const pacientes = api("/pacientes");
  const profissionais = api("/profissionais");
  const internacoes = api("/internacoes?status=ATIVA");
  const [resIndicadores, resPacientes, resProfissionais, resInternacoes] = await Promise.all([
    consultas, pacientes, profissionais, internacoes
  ]);

  if (resIndicadores.ok) {
    const indicadores = resIndicadores.dados;
    $("#consultasConcluidas").textContent = indicadores.consultasConcluidas;
    $("#quartosOcupados").textContent = indicadores.quartosOcupados;
    $("#quartosDisponiveis").textContent = indicadores.quartosDisponiveis;
    atualizarLista("#atendimentosPorModalidade", indicadores.atendimentosPorModalidade);
    atualizarLista("#atendimentosPorProfissional", indicadores.atendimentosPorProfissional);
  } else {
    exibirErro(resIndicadores.dados?.mensagem || "Não foi possível carregar os indicadores.");
  }

  if (resPacientes.ok) $("#totalPacientes").textContent = resPacientes.dados.length;
  if (resProfissionais.ok) $("#totalProfissionais").textContent = resProfissionais.dados.length;
  if (resInternacoes.ok) $("#internacoesAtivas").textContent = resInternacoes.dados.length;

  const falhas = [resPacientes, resProfissionais, resInternacoes].filter(resposta => !resposta.ok);
  if (falhas.length) {
    exibirErro(falhas.map(resposta => resposta.dados?.mensagem || "Falha ao carregar dados do dashboard.")
      .join(" "));
  }
}

carregarDashboard();
