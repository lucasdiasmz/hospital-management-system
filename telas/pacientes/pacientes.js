/*
 * Lista de pacientes ligada à API (Sprint 3, Pessoa 2).
 *   GET    /pacientes                  -> preenche a tabela
 *   GET    /pacientes/{id}/internacoes -> histórico de internações do paciente
 *   DELETE /pacientes/{id}             -> remove (a API recusa se houver registros ligados)
 * A busca por texto filtra a tabela já carregada (nome, CPF ou telefone).
 */

const NOMES_STATUS = { ATIVA: "Ativa", ENCERRADA: "Alta", CANCELADA: "Cancelada" };

const corpoTabela = document.getElementById("corpoTabela");
const campoBusca = document.getElementById("busca");
const mensagem = document.getElementById("mensagem");
const painelInternacoes = document.getElementById("painelInternacoes");

let pacientes = [];

/** "52998224725" -> "529.982.247-25" */
function formatarCpf(cpf) {
  const d = String(cpf).replace(/\D/g, "");
  return d.length === 11 ? d.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, "$1.$2.$3-$4") : cpf;
}

function mostrarMensagem(texto, sucesso = false) {
  mensagem.textContent = texto;
  mensagem.className = sucesso ? "mensagem mensagem--sucesso" : "mensagem";
  mensagem.hidden = false;
}

function carregarPacientes() {
  api("/pacientes").then(resposta => {
    if (!resposta.ok) {
      corpoTabela.innerHTML = '<tr><td colspan="4" class="vazio">Não foi possível carregar os pacientes.</td></tr>';
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    pacientes = resposta.dados;
    desenharTabela();
  });
}

function desenharTabela() {
  const termo = campoBusca.value.trim().toLowerCase();
  const soDigitos = termo.replace(/\D/g, "");
  const visiveis = pacientes.filter(p =>
    p.nome.toLowerCase().includes(termo) ||
    (soDigitos && (p.cpf.replace(/\D/g, "").includes(soDigitos) || p.telefone.replace(/\D/g, "").includes(soDigitos))));

  if (visiveis.length === 0) {
    corpoTabela.innerHTML = '<tr><td colspan="4" class="vazio">Nenhum paciente encontrado.</td></tr>';
    return;
  }

  corpoTabela.innerHTML = visiveis.map(p => `
    <tr>
      <td>${escaparHtml(p.nome)}</td>
      <td>${escaparHtml(formatarCpf(p.cpf))}</td>
      <td>${escaparHtml(p.telefone)}</td>
      <td class="acoes">
        <select data-id="${p.id}" aria-label="Ações do paciente">
          <option value="">Ações...</option>
          <option value="internacoes">Ver internações</option>
          <option value="excluir">Excluir</option>
        </select>
      </td>
    </tr>`).join("");
}

function mostrarInternacoes(paciente) {
  api(`/pacientes/${paciente.id}/internacoes`).then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    document.getElementById("internacoesPaciente").textContent = paciente.nome;
    document.getElementById("listaInternacoes").innerHTML = resposta.dados.length === 0
      ? "<li>Nenhuma internação registrada.</li>"
      : resposta.dados.map(i => `
        <li><strong>Quarto ${escaparHtml(i.quarto.numero)}</strong>
            (${NOMES_STATUS[i.status]}): entrada ${formatarData(i.dataEntrada.split("T")[0])},
            saída ${i.dataEfetivaAlta ? formatarData(i.dataEfetivaAlta) : "-"},
            responsável ${escaparHtml(i.profissional.nome)}</li>`).join("");
    painelInternacoes.hidden = false;
    painelInternacoes.scrollIntoView({ behavior: "smooth", block: "nearest" });
  });
}

function excluir(paciente) {
  if (!confirm(`Excluir o paciente ${paciente.nome}?`)) return;
  api(`/pacientes/${paciente.id}`, "DELETE").then(resposta => {
    if (resposta.ok) {
      mostrarMensagem(`Paciente ${paciente.nome} excluído.`, true);
    } else {
      mostrarMensagem(resposta.dados.mensagem);
    }
    carregarPacientes();
  });
}

corpoTabela.addEventListener("change", evento => {
  const select = evento.target;
  if (select.tagName !== "SELECT" || !select.value) return;
  const paciente = pacientes.find(p => p.id === Number(select.dataset.id));
  if (select.value === "internacoes") mostrarInternacoes(paciente);
  if (select.value === "excluir") excluir(paciente);
  select.value = "";
});

document.querySelectorAll("[data-fechar]").forEach(botao =>
  botao.addEventListener("click", () => { document.getElementById(botao.dataset.fechar).hidden = true; }));

campoBusca.addEventListener("input", desenharTabela);

carregarPacientes();
