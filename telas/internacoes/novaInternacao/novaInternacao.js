/*
 * Nova internação ligada à API (Sprint 3, Pessoa 2).
 *   GET  /pacientes              -> lista de pacientes
 *   GET  /quartos?comVaga=true   -> só quartos com leito livre
 *   GET  /profissionais          -> só os ativos
 *   POST /internacoes            -> interna
 *
 * As regras ficam no back-end: quarto lotado (QuartoSemVagasException), paciente que já
 * está internado ou UTI/isolamento sem justificativa voltam 422 com a mensagem da API.
 */

const NOMES_TIPO_QUARTO = { ENFERMARIA: "Enfermaria", APARTAMENTO: "Apartamento", UTI: "UTI", ISOLAMENTO: "Isolamento" };

const form = document.getElementById("formInternacao");
const campoPaciente = document.getElementById("paciente");
const campoQuarto = document.getElementById("quarto");
const campoProfissional = document.getElementById("profissional");
const campoObservacoes = document.getElementById("observacoes");
const marcaObrigatoria = document.getElementById("obsObrigatoria");
const mensagem = document.getElementById("mensagem");

let quartos = [];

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

function carregar(caminho, select, textoVazio, textoSemItens, filtro, textoDoItem, depois) {
  api(caminho).then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    const itens = resposta.dados.filter(filtro);
    preencherSelect(select, itens, itens.length > 0 ? textoVazio : textoSemItens, textoDoItem);
    if (depois) depois(itens);
  });
}

/** UTI e isolamento exigem justificativa clínica nas observações. */
function atualizarObservacoes() {
  const quarto = quartos.find(q => q.id === Number(campoQuarto.value));
  const exige = quarto && (quarto.tipo === "UTI" || quarto.tipo === "ISOLAMENTO");
  marcaObrigatoria.hidden = !exige;
  campoObservacoes.required = Boolean(exige);
}

form.addEventListener("submit", evento => {
  evento.preventDefault();
  if (!form.checkValidity()) {
    mostrarMensagem("Preencha todos os campos obrigatórios (*).");
    return;
  }
  const internacao = {
    pacienteId: Number(campoPaciente.value),
    quartoId: Number(campoQuarto.value),
    profissionalId: Number(campoProfissional.value),
    dataPrevistaAlta: document.getElementById("dataPrevistaAlta").value || null,
    observacoes: campoObservacoes.value
  };
  api("/internacoes", "POST", internacao).then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    mostrarMensagem("Paciente internado! Voltando para a lista...", true);
    setTimeout(() => { window.location.href = "../internacao.html"; }, 1200);
  });
});

campoQuarto.addEventListener("change", atualizarObservacoes);

carregar("/pacientes", campoPaciente, "Selecione o paciente", "Nenhum paciente cadastrado",
  () => true, p => p.nome);
carregar("/quartos?comVaga=true", campoQuarto, "Selecione o quarto", "Nenhum quarto com vaga",
  () => true, q => `${q.numero} - ${NOMES_TIPO_QUARTO[q.tipo]} (${q.ocupacaoAtual}/${q.capacidadeMaxima} ocupados)`,
  itens => { quartos = itens; });
carregar("/profissionais", campoProfissional, "Selecione o profissional", "Nenhum profissional ativo",
  p => p.ativo !== false, p => `${p.nome} (${p.registroProfissional})`);
