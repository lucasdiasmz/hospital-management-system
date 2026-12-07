"use strict";

const form = document.getElementById("formularioProfissional");
const categoria = document.getElementById("categoria");
const campoEspecialidade = document.getElementById("campoEspecialidade");
const especialidade = document.getElementById("especialidade");
const campoAreaCirurgica = document.getElementById("campoAreaCirurgica");
const areaCirurgica = document.getElementById("areaCirurgica");
const campoRqe = document.getElementById("campoRqe");
const rqe = document.getElementById("rqe");
const mensagem = document.getElementById("mensagem");
const botaoSalvar = document.getElementById("botaoSalvar");

function mostrarMensagem(texto, sucesso = false) {
  mensagem.textContent = texto;
  mensagem.className = sucesso ? "mensagem mensagem--sucesso" : "mensagem";
  mensagem.hidden = false;
}

function atualizarCamposPorCategoria() {
  const especialista = categoria.value === "ESPECIALISTA";
  const cirurgiao = categoria.value === "CIRURGIAO";
  campoEspecialidade.hidden = !especialista;
  especialidade.required = especialista;
  if (!especialista) especialidade.value = "";

  campoAreaCirurgica.hidden = !cirurgiao;
  campoRqe.hidden = !cirurgiao;
  areaCirurgica.required = cirurgiao;
  rqe.required = cirurgiao;
  if (!cirurgiao) {
    areaCirurgica.value = "";
    rqe.value = "";
  }
}

categoria.addEventListener("change", atualizarCamposPorCategoria);

form.addEventListener("submit", async event => {
  event.preventDefault();
  const dados = {
    categoria: categoria.value,
    nome: document.getElementById("nome").value.trim(),
    registroProfissional: document.getElementById("registro").value.trim(),
    telefone: document.getElementById("telefone").value.trim() || null,
    email: document.getElementById("email").value.trim() || null,
    especialidade: especialidade.value || null,
    areaCirurgica: areaCirurgica.value.trim() || null,
    rqe: rqe.value.trim() || null
  };

  botaoSalvar.disabled = true;
  const resposta = await api("/profissionais", "POST", dados);
  botaoSalvar.disabled = false;
  if (!resposta.ok) {
    mostrarMensagem(resposta.dados.mensagem);
    return;
  }
  mostrarMensagem(`Profissional ${resposta.dados.nome} cadastrado com sucesso.`, true);
  form.reset();
  atualizarCamposPorCategoria();
});

atualizarCamposPorCategoria();
