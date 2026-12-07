"use strict";

const $ = selector => document.querySelector(selector);
const elements = {
  patientSelect: $("#patientSelect"), patientSearch: $("#patientSearch"),
  name: $("#patientName"), cpf: $("#patientCpf"), birth: $("#patientBirth"), initials: $("#patientInitials"),
  consultationsBody: $("#consultationsBody"), consultationsMobile: $("#consultationsMobile"),
  admissionsBody: $("#admissionsBody"), admissionsMobile: $("#admissionsMobile"),
  consultationsCount: $("#consultationsCount"), admissionsCount: $("#admissionsCount"), relevant: $("#relevantInfo"),
  sidebar: $("#sidebar"), overlay: $("#sidebarOverlay"), menuButton: $("#menuButton"), toast: $("#toast")
};

let patients = [];
let historyRequest = 0;

function initials(name) {
  return name.split(" ").slice(0, 2).map(part => part[0]).join("").toUpperCase();
}
function countLabel(total) { return `${total} ${total === 1 ? "registro" : "registros"}`; }
function emptyRow(columns, message) { return `<tr><td colspan="${columns}" class="empty-state">${escaparHtml(message)}</td></tr>`; }
function mobileCards(items, fields, emptyMessage) {
  if (!items.length) return `<div class="empty-state">${escaparHtml(emptyMessage)}</div>`;
  return items.map(item => `<article class="mobile-record"><dl>${fields.map(field =>
    `<div><dt>${escaparHtml(field.label)}</dt><dd>${escaparHtml(item[field.key])}</dd></div>`).join("")}</dl></article>`).join("");
}
function formatarCpf(cpf) {
  const numeros = String(cpf || "").replace(/\D/g, "");
  return numeros.length === 11 ? numeros.replace(/(\d{3})(\d{3})(\d{3})(\d{2})/, "$1.$2.$3-$4") : cpf || "-";
}
function valorAtendimento(atendimento) {
  return atendimento.motivo || atendimento.descricao || atendimento.queixaPrincipal || "-";
}
function situacaoAtendimento(atendimento) {
  return atendimento.situacao || atendimento.status || "-";
}
function renderAtendimentos(atendimentos) {
  const itens = atendimentos.map(atendimento => ({
    data: formatarData(atendimento.data),
    modalidade: atendimento.tipo || "-",
    profissional: atendimento.profissional?.nome || "Sem profissional",
    detalhes: valorAtendimento(atendimento),
    situacao: situacaoAtendimento(atendimento)
  }));
  elements.consultationsCount.textContent = countLabel(itens.length);
  elements.consultationsBody.innerHTML = itens.length
    ? itens.map(item => `<tr><td>${escaparHtml(item.data)}</td><td>${escaparHtml(item.modalidade)}</td><td>${escaparHtml(item.profissional)}</td><td>${escaparHtml(item.detalhes)}</td><td>${escaparHtml(item.situacao)}</td></tr>`).join("")
    : emptyRow(5, "Nenhum atendimento registrado.");
  elements.consultationsMobile.innerHTML = mobileCards(itens, [
    {label:"Data", key:"data"}, {label:"Modalidade", key:"modalidade"}, {label:"Profissional", key:"profissional"},
    {label:"Detalhes", key:"detalhes"}, {label:"Situação", key:"situacao"}
  ], "Nenhum atendimento registrado.");
}
function renderInternacoes(internacoes) {
  const itens = internacoes.map(internacao => ({
    entry: internacao.dataEntrada ? formatarData(internacao.dataEntrada.substring(0, 10)) : "-",
    discharge: internacao.dataEfetivaAlta ? formatarData(internacao.dataEfetivaAlta) : internacao.status === "ATIVA" ? "Em andamento" : "-",
    room: internacao.quarto?.numero || "-",
    notes: internacao.observacoes || "-"
  }));
  elements.admissionsCount.textContent = countLabel(itens.length);
  elements.admissionsBody.innerHTML = itens.length
    ? itens.map(item => `<tr><td>${escaparHtml(item.entry)}</td><td>${escaparHtml(item.discharge)}</td><td>${escaparHtml(item.room)}</td><td>${escaparHtml(item.notes)}</td></tr>`).join("")
    : emptyRow(4, "Nenhuma internação registrada.");
  elements.admissionsMobile.innerHTML = mobileCards(itens, [
    {label:"Entrada", key:"entry"}, {label:"Alta", key:"discharge"}, {label:"Quarto", key:"room"}, {label:"Observações", key:"notes"}
  ], "Nenhuma internação registrada.");
}
function updatePatient(patient) {
  elements.name.textContent = patient.nome;
  elements.cpf.textContent = formatarCpf(patient.cpf);
  elements.birth.textContent = patient.dataNascimento ? formatarData(patient.dataNascimento) : "-";
  elements.initials.textContent = initials(patient.nome);
  elements.relevant.textContent = "Nenhuma informação adicional registrada.";
}
async function renderPatient(id) {
  const patient = patients.find(item => String(item.id) === String(id));
  if (!patient) return;
  updatePatient(patient);
  const request = ++historyRequest;
  elements.consultationsBody.innerHTML = emptyRow(5, "Carregando atendimentos...");
  elements.admissionsBody.innerHTML = emptyRow(4, "Carregando internações...");

  const [resAtendimentos, resInternacoes] = await Promise.all([
    api(`/atendimentos?pacienteId=${encodeURIComponent(patient.id)}&ordem=data`),
    api(`/pacientes/${encodeURIComponent(patient.id)}/internacoes`)
  ]);
  if (request !== historyRequest) return;
  if (resAtendimentos.ok) renderAtendimentos(resAtendimentos.dados);
  else elements.consultationsBody.innerHTML = emptyRow(5, resAtendimentos.dados?.mensagem || "Não foi possível carregar atendimentos.");
  if (resInternacoes.ok) renderInternacoes(resInternacoes.dados);
  else elements.admissionsBody.innerHTML = emptyRow(4, resInternacoes.dados?.mensagem || "Não foi possível carregar internações.");
}
function filtrarPacientes() {
  const consulta = elements.patientSearch.value.trim().toLocaleLowerCase("pt-BR");
  const termoNumerico = consulta.replace(/\D/g, "");
  const correspondentes = patients.filter(patient =>
    patient.nome.toLocaleLowerCase("pt-BR").includes(consulta)
    || (termoNumerico && String(patient.cpf).replace(/\D/g, "").includes(termoNumerico)));
  const idSelecionado = elements.patientSelect.value;
  elements.patientSelect.innerHTML = correspondentes.length
    ? correspondentes.map(patient => `<option value="${patient.id}">${escaparHtml(patient.nome)}</option>`).join("")
    : '<option value="">Nenhum paciente encontrado</option>';
  if (!correspondentes.length) {
    historyRequest++;
    elements.name.textContent = "Nenhum paciente encontrado";
    elements.cpf.textContent = "-";
    elements.birth.textContent = "-";
    elements.initials.textContent = "-";
    elements.consultationsCount.textContent = countLabel(0);
    elements.admissionsCount.textContent = countLabel(0);
    elements.consultationsBody.innerHTML = emptyRow(5, "Nenhum atendimento encontrado.");
    elements.admissionsBody.innerHTML = emptyRow(4, "Nenhuma internação encontrada.");
    elements.consultationsMobile.innerHTML = mobileCards([], [], "Nenhum atendimento encontrado.");
    elements.admissionsMobile.innerHTML = mobileCards([], [], "Nenhuma internação encontrada.");
    return;
  }
  if (correspondentes.some(patient => String(patient.id) === idSelecionado)) {
    elements.patientSelect.value = idSelecionado;
  } else if (correspondentes.length) {
    elements.patientSelect.value = String(correspondentes[0].id);
    renderPatient(correspondentes[0].id);
  }
}
async function carregarPacientes() {
  const resposta = await api("/pacientes");
  if (!resposta.ok) {
    elements.patientSelect.innerHTML = '<option value="">Não foi possível carregar</option>';
    elements.consultationsBody.innerHTML = emptyRow(5, resposta.dados?.mensagem || "Não foi possível carregar pacientes.");
    return;
  }
  patients = resposta.dados;
  elements.patientSelect.innerHTML = patients.length
    ? patients.map(patient => `<option value="${patient.id}">${escaparHtml(patient.nome)}</option>`).join("")
    : '<option value="">Nenhum paciente cadastrado</option>';
  if (patients.length) renderPatient(patients[0].id);
}
function showToast(message) {
  elements.toast.textContent = message; elements.toast.classList.add("show");
  window.clearTimeout(showToast.timer); showToast.timer = window.setTimeout(() => elements.toast.classList.remove("show"), 2200);
}
function closeMenu() {
  elements.sidebar.classList.remove("open"); elements.overlay.classList.remove("show");
  elements.menuButton.setAttribute("aria-expanded", "false");
}

elements.patientSelect.addEventListener("change", event => renderPatient(event.target.value));
elements.patientSearch.addEventListener("input", filtrarPacientes);
elements.menuButton.addEventListener("click", () => {
  const open = elements.sidebar.classList.toggle("open"); elements.overlay.classList.toggle("show", open);
  elements.menuButton.setAttribute("aria-expanded", String(open));
});
elements.overlay.addEventListener("click", closeMenu);
document.addEventListener("keydown", event => { if (event.key === "Escape") closeMenu(); });
$("#printButton").addEventListener("click", () => window.print());
$("#globalSearch").addEventListener("keydown", event => { if (event.key === "Enter") showToast(`Busca por “${event.target.value}” enviada.`); });
$(".logout").addEventListener("click", () => showToast("Ação de saída pronta para integração com o backend."));

carregarPacientes();
