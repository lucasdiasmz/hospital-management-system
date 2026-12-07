"use strict";

const corpoTabela = document.getElementById("corpoTabela");
const campoBusca = document.getElementById("busca");
const filtroCategoria = document.getElementById("filtroCategoria");
const mensagem = document.getElementById("mensagem");

let profissionais = [];

function mostrarMensagem(texto, sucesso = false) {
  mensagem.textContent = texto;
  mensagem.className = sucesso ? "mensagem mensagem--sucesso" : "mensagem";
  mensagem.hidden = false;
}

function descricaoCategoria(profissional) {
  if (profissional.categoria === "ESPECIALISTA") {
    return `Especialista - ${profissional.especialidade || "Sem especialidade"}`;
  }
  if (profissional.categoria === "CIRURGIAO") {
    return `Cirurgião - ${profissional.areaCirurgica || "Sem área informada"}`;
  }
  return "Clínico geral";
}

function desenharTabela() {
  const termo = campoBusca.value.trim().toLocaleLowerCase("pt-BR");
  const categoria = filtroCategoria.value;
  const visiveis = profissionais.filter(profissional => {
    const texto = [
      profissional.nome, profissional.registroProfissional, profissional.especialidade,
      profissional.areaCirurgica, profissional.telefone, profissional.email
    ].filter(Boolean).join(" ").toLocaleLowerCase("pt-BR");
    return (!categoria || profissional.categoria === categoria) && texto.includes(termo);
  });

  if (!visiveis.length) {
    corpoTabela.innerHTML = '<tr><td colspan="7" class="vazio">Nenhum profissional encontrado.</td></tr>';
    return;
  }

  corpoTabela.innerHTML = visiveis.map(profissional => `
    <tr>
      <td>${escaparHtml(profissional.nome)}</td>
      <td>${escaparHtml(profissional.registroProfissional)}</td>
      <td>${escaparHtml(descricaoCategoria(profissional))}</td>
      <td>${escaparHtml(profissional.telefone || "-")}</td>
      <td>${escaparHtml(profissional.email || "-")}</td>
      <td>${profissional.ativo ? "Ativo" : "Inativo"}</td>
      <td><button class="acao-profissional" type="button" data-id="${profissional.id}">
        ${profissional.ativo ? "Desativar" : "Reativar"}
      </button></td>
    </tr>`).join("");
}

async function carregarProfissionais() {
  const resposta = await api("/profissionais?incluirInativos=true");
  if (!resposta.ok) {
    corpoTabela.innerHTML = '<tr><td colspan="7" class="vazio">Não foi possível carregar os profissionais.</td></tr>';
    mostrarMensagem(resposta.dados.mensagem);
    return;
  }
  profissionais = resposta.dados;
  desenharTabela();
}

async function alterarAtivo(id) {
  const profissional = profissionais.find(item => item.id === Number(id));
  if (!profissional) return;
  const acao = profissional.ativo ? "desativar" : "reativar";
  const resposta = await api(`/profissionais/${profissional.id}/${acao}`, "PATCH");
  if (!resposta.ok) {
    mostrarMensagem(resposta.dados.mensagem);
    return;
  }
  mostrarMensagem(`Profissional ${profissional.nome} ${profissional.ativo ? "desativado" : "reativado"}.`, true);
  await carregarProfissionais();
}

campoBusca.addEventListener("input", desenharTabela);
filtroCategoria.addEventListener("change", desenharTabela);
corpoTabela.addEventListener("click", event => {
  const botao = event.target.closest("button[data-id]");
  if (botao) alterarAtivo(botao.dataset.id);
});

carregarProfissionais();
