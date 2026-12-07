/*
 * Fila de emergência ligada à API (Sprint 3).
 *   GET   /consultas/emergencias?status=        -> fila já ordenada pela prioridade (Comparator no back-end)
 *   POST  /consultas/emergencias                -> registra a chegada do paciente
 *   PATCH /consultas/emergencias/{id}/iniciar   -> médico assume o atendimento
 *   PATCH /consultas/emergencias/{id}/concluir  -> encerra o atendimento
 * A tela não reordena nada: mostra a ordem que a API devolve (crítica, alta, moderada, baixa
 * e, dentro da mesma prioridade, quem chegou primeiro).
 */

const NOMES_PRIORIDADE = { CRITICA: "Crítica", ALTA: "Alta", MODERADA: "Moderada", BAIXA: "Baixa" };
const NOMES_STATUS = { AGUARDANDO: "Aguardando", INICIADO: "Em atendimento", CONCLUIDO: "Concluído" };

const corpoTabela = document.getElementById("corpoTabela");
const campoBusca = document.getElementById("busca");
const filtroStatus = document.getElementById("filtroStatus");
const mensagem = document.getElementById("mensagem");

let emergencias = [];
let selecionada = null;

function mostrarMensagem(texto, sucesso = false) {
  mensagem.textContent = texto;
  mensagem.className = sucesso ? "mensagem mensagem--sucesso" : "mensagem";
  mensagem.hidden = false;
}

function carregarEmergencias() {
  const status = filtroStatus.value;
  api(status ? "/consultas/emergencias?status=" + status : "/consultas/emergencias").then(resposta => {
    if (!resposta.ok) {
      corpoTabela.innerHTML = '<tr><td colspan="7" class="vazio">Não foi possível carregar a fila.</td></tr>';
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    emergencias = resposta.dados;
    desenharTabela();
  });
}

function desenharTabela() {
  const termo = campoBusca.value.trim().toLowerCase();
  const visiveis = emergencias.filter(e =>
    e.paciente.nome.toLowerCase().includes(termo) || (e.queixaPrincipal || "").toLowerCase().includes(termo));

  if (visiveis.length === 0) {
    corpoTabela.innerHTML = '<tr><td colspan="7" class="vazio">Nenhum atendimento de emergência encontrado.</td></tr>';
    return;
  }

  corpoTabela.innerHTML = visiveis.map(e => `
    <tr>
      <td><span class="selo selo--${e.prioridade.toLowerCase()}">${NOMES_PRIORIDADE[e.prioridade]}</span></td>
      <td>${escaparHtml(e.paciente.nome)}</td>
      <td>${escaparHtml(e.queixaPrincipal)}</td>
      <td>${formatarData(e.data)} ${formatarHorario(e.horario)}</td>
      <td>${e.profissional ? escaparHtml(e.profissional.nome) : "-"}</td>
      <td><span class="selo selo--${e.status.toLowerCase()}">${NOMES_STATUS[e.status]}</span></td>
      <td class="acoes">${botaoDeAcao(e)}</td>
    </tr>`).join("");
}

function botaoDeAcao(emergencia) {
  if (emergencia.status === "AGUARDANDO") {
    return `<select data-id="${emergencia.id}" aria-label="Ações"><option value="">Ações...</option><option value="iniciar">Iniciar atendimento</option></select>`;
  }
  if (emergencia.status === "INICIADO") {
    return `<select data-id="${emergencia.id}" aria-label="Ações"><option value="">Ações...</option><option value="concluir">Concluir</option></select>`;
  }
  return "-";
}

function abrirPainel(id) {
  document.querySelectorAll(".painel").forEach(p => { p.hidden = true; });
  const painel = document.getElementById(id);
  painel.hidden = false;
  painel.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

function preencherSelect(select, itens, textoVazio, textoDoItem) {
  select.innerHTML = itens.length === 0
    ? `<option value="">${textoVazio}</option>`
    : itens.map(item => `<option value="${item.id}">${escaparHtml(textoDoItem(item))}</option>`).join("");
}

function carregarPacientes() {
  api("/pacientes").then(resposta => {
    if (resposta.ok) preencherSelect(document.getElementById("paciente"), resposta.dados, "Nenhum paciente cadastrado", p => p.nome);
  });
}

function carregarMedicos() {
  api("/profissionais").then(resposta => {
    if (resposta.ok) {
      preencherSelect(document.getElementById("medico"), resposta.dados, "Nenhum profissional ativo",
        p => `${p.nome} (${p.registroProfissional})`);
    }
  });
}

/** Faz a chamada, mostra a resposta e recarrega a fila. */
function enviar(caminho, metodo, corpo, textoSucesso) {
  api(caminho, metodo, corpo).then(resposta => {
    if (resposta.ok) {
      document.querySelectorAll(".painel").forEach(p => { p.hidden = true; });
      mostrarMensagem(textoSucesso, true);
    } else {
      mostrarMensagem(resposta.dados.mensagem);
    }
    carregarEmergencias();
  });
}

document.getElementById("btnNovaEmergencia").addEventListener("click", () => {
  carregarPacientes();
  abrirPainel("painelNova");
});

document.getElementById("formEmergencia").addEventListener("submit", evento => {
  evento.preventDefault();
  const pacienteId = document.getElementById("paciente").value;
  if (!pacienteId) {
    mostrarMensagem("Escolha o paciente.");
    return;
  }
  const corpo = {
    pacienteId: Number(pacienteId),
    prioridade: document.getElementById("prioridade").value,
    queixaPrincipal: document.getElementById("queixa").value
  };
  enviar("/consultas/emergencias", "POST", corpo, "Emergência registrada. A fila foi reordenada pela prioridade.");
  document.getElementById("formEmergencia").reset();
});

document.getElementById("formIniciar").addEventListener("submit", evento => {
  evento.preventDefault();
  const medicoId = document.getElementById("medico").value;
  if (!medicoId) {
    mostrarMensagem("Escolha o médico responsável.");
    return;
  }
  enviar(`/consultas/emergencias/${selecionada.id}/iniciar`, "PATCH", { profissionalId: Number(medicoId) },
    "Atendimento iniciado.");
});

document.getElementById("formConcluir").addEventListener("submit", evento => {
  evento.preventDefault();
  enviar(`/consultas/emergencias/${selecionada.id}/concluir`, "PATCH",
    { texto: document.getElementById("observacoesFinais").value }, "Atendimento concluído.");
  document.getElementById("formConcluir").reset();
});

corpoTabela.addEventListener("change", evento => {
  const select = evento.target;
  if (select.tagName !== "SELECT" || !select.value) return;
  selecionada = emergencias.find(e => e.id === Number(select.dataset.id));
  if (select.value === "iniciar") {
    document.getElementById("iniciarPaciente").textContent = selecionada.paciente.nome;
    carregarMedicos();
    abrirPainel("painelIniciar");
  } else if (select.value === "concluir") {
    document.getElementById("concluirPaciente").textContent = selecionada.paciente.nome;
    abrirPainel("painelConcluir");
  }
  select.value = "";
});

document.querySelectorAll("[data-fechar]").forEach(botao =>
  botao.addEventListener("click", () => { document.getElementById(botao.dataset.fechar).hidden = true; }));

campoBusca.addEventListener("input", desenharTabela);
filtroStatus.addEventListener("change", carregarEmergencias);

carregarEmergencias();
