/*
 * Agendamento de consulta ligado à API (Sprint 3).
 *   GET  /pacientes       -> lista de pacientes
 *   GET  /profissionais   -> lista de profissionais (filtrada pelo tipo da consulta)
 *   POST /consultas       -> agenda
 *
 * As regras ficam no back-end. Se o médico já tiver atendimento no horário, se o paciente
 * já tiver outro atendimento ao mesmo tempo ou se o profissional não atender aquele tipo
 * de consulta, a API responde 422 e a mensagem dela aparece no topo do formulário.
 */

const form = document.getElementById("formConsulta");
const campoTipo = document.getElementById("tipo");
const campoEspecialidade = document.getElementById("especialidade");
const blocoEspecialidade = document.getElementById("campoEspecialidade");
const campoPaciente = document.getElementById("paciente");
const campoProfissional = document.getElementById("profissional");
const mensagem = document.getElementById("mensagem");

let profissionais = [];

function mostrarMensagem(texto, sucesso = false) {
  mensagem.textContent = texto;
  mensagem.className = sucesso ? "mensagem mensagem--sucesso" : "mensagem";
  mensagem.hidden = false;
  window.scrollTo({ top: 0, behavior: "smooth" });
}

function preencherSelect(select, itens, textoVazio, textoDoItem) {
  const primeira = `<option value="" selected disabled hidden>${textoVazio}</option>`;
  select.innerHTML = primeira + itens
    .map(item => `<option value="${item.id}">${escaparHtml(textoDoItem(item))}</option>`)
    .join("");
}

function carregarPacientes() {
  api("/pacientes").then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    preencherSelect(campoPaciente, resposta.dados, "Selecione o paciente", p => p.nome);
  });
}

function carregarProfissionais() {
  api("/profissionais").then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    profissionais = resposta.dados;
    atualizarProfissionais();
  });
}

/** Rotina: só clínicos gerais. Especializada: só especialistas da especialidade escolhida. */
function atualizarProfissionais() {
  const especializada = campoTipo.value === "ESPECIALIZADA";
  blocoEspecialidade.hidden = !especializada;

  const compativeis = profissionais.filter(p => especializada
    ? p.categoria === "ESPECIALISTA" && p.especialidade === campoEspecialidade.value
    : p.categoria === "CLINICO_GERAL");

  const textoVazio = compativeis.length > 0 ? "Selecione o profissional" : "Nenhum profissional disponível para este tipo";
  preencherSelect(campoProfissional, compativeis, textoVazio, p => `${p.nome} (${p.registroProfissional})`);
}

function montarConsulta() {
  const especializada = campoTipo.value === "ESPECIALIZADA";
  return {
    tipo: campoTipo.value,
    data: document.getElementById("data").value,
    horario: document.getElementById("horario").value,
    pacienteId: Number(campoPaciente.value),
    profissionalId: Number(campoProfissional.value),
    motivo: document.getElementById("motivo").value,
    observacoes: document.getElementById("observacoes").value,
    especialidade: especializada ? campoEspecialidade.value : null
  };
}

form.addEventListener("submit", evento => {
  evento.preventDefault();
  if (!form.checkValidity()) {
    mostrarMensagem("Preencha todos os campos obrigatórios (*).");
    return;
  }
  api("/consultas", "POST", montarConsulta()).then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    mostrarMensagem("Consulta agendada! Voltando para a lista...", true);
    setTimeout(() => { window.location.href = "../consultas.html"; }, 1200);
  });
});

campoTipo.addEventListener("change", atualizarProfissionais);
campoEspecialidade.addEventListener("change", atualizarProfissionais);

carregarPacientes();
carregarProfissionais();
