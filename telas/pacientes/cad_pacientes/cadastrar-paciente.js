/*
 * Cadastro de paciente ligado à API (Sprint 3, Pessoa 2).
 *   POST /pacientes -> cadastra
 * CPF inválido ou repetido, e-mail inválido e data de nascimento no futuro voltam
 * da API (400/409/422) e a mensagem dela aparece no topo do formulário.
 */

const form = document.getElementById("formPaciente");
const mensagem = document.getElementById("mensagem");

function mostrarMensagem(texto, sucesso = false) {
  mensagem.textContent = texto;
  mensagem.className = sucesso ? "mensagem mensagem--sucesso" : "mensagem";
  mensagem.hidden = false;
  window.scrollTo({ top: 0, behavior: "smooth" });
}

form.addEventListener("submit", evento => {
  evento.preventDefault();
  if (!form.checkValidity()) {
    mostrarMensagem("Preencha todos os campos obrigatórios (*) corretamente.");
    return;
  }
  const paciente = {
    nome: document.getElementById("nome").value,
    cpf: document.getElementById("cpf").value,
    dataNascimento: document.getElementById("nascimento").value,
    telefone: document.getElementById("telefone").value,
    endereco: document.getElementById("endereco").value,
    email: document.getElementById("email").value
  };
  api("/pacientes", "POST", paciente).then(resposta => {
    if (!resposta.ok) {
      mostrarMensagem(resposta.dados.mensagem);
      return;
    }
    mostrarMensagem("Paciente cadastrado! Voltando para a lista...", true);
    setTimeout(() => { window.location.href = "../pacientes.html"; }, 1200);
  });
});
