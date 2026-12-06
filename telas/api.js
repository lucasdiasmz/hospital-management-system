/*
 * Ligação das telas com a API REST (Sprint 3).
 * Todas as telas usam a mesma função api(): é só incluir este arquivo antes do JS da tela.
 *
 *   api("/consultas").then(r => { if (r.ok) { ... r.dados ... } else { mostrarErro(r.dados.mensagem) } })
 *
 * A API devolve os erros no formato { status, mensagem, momento } (ErroResponse),
 * então r.dados.mensagem sempre tem o texto para mostrar ao usuário.
 */
const API_URL = "http://localhost:8080";

function api(caminho, metodo = "GET", corpo = null) {
  const opcoes = { method: metodo, headers: {} };
  if (corpo !== null) {
    opcoes.headers["Content-Type"] = "application/json";
    opcoes.body = JSON.stringify(corpo);
  }
  return fetch(API_URL + caminho, opcoes)
    .then(resposta => resposta.text().then(texto => ({
      ok: resposta.ok,
      status: resposta.status,
      dados: texto ? JSON.parse(texto) : null
    })))
    .catch(() => ({
      ok: false,
      status: 0,
      dados: { mensagem: "Não foi possível falar com a API. Ela está rodando em " + API_URL + "?" }
    }));
}

/** "2026-12-10" -> "10/12/2026" */
function formatarData(iso) {
  if (!iso) return "-";
  const [ano, mes, dia] = iso.split("-");
  return `${dia}/${mes}/${ano}`;
}

/** "10:00:00" -> "10:00" */
function formatarHorario(horario) {
  return horario ? horario.substring(0, 5) : "-";
}

/** Evita que texto vindo do banco vire HTML na página. */
function escaparHtml(texto) {
  const div = document.createElement("div");
  div.textContent = texto == null ? "" : String(texto);
  return div.innerHTML;
}
