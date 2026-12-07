# Hospital Vida

Sistema de Gestão Hospitalar desenvolvido a partir de wireframes de alta fidelidade para centralizar o gerenciamento de pacientes, profissionais, consultas, internações, quartos e históricos clínicos.

> Este repositório contém o frontend do projeto (pasta `telas/`) e a API REST em Spring Boot (pasta `backend/`, veja o [README do backend](backend/README.md)).

## Sumário

- [Sobre o projeto](#sobre-o-projeto)
- [Funcionalidades](#funcionalidades)
- [Telas previstas](#telas-previstas)
- [Tecnologias utilizadas](#tecnologias-utilizadas)
- [Estrutura do repositório](#estrutura-do-repositório)
- [Como executar](#como-executar)
- [Navegação entre as telas](#navegação-entre-as-telas)
- [Tela de histórico](#tela-de-histórico)
- [Integração com o backend](#integração-com-o-backend)
- [Boas práticas](#boas-práticas)
- [Próximos passos](#próximos-passos)

## Sobre o projeto

O **Hospital Vida** é uma interface web para apoio à gestão hospitalar. O sistema foi planejado para oferecer uma navegação simples entre os principais módulos administrativos e clínicos do hospital.

O frontend segue uma identidade visual consistente, com:

- menu lateral de navegação;
- barra superior de pesquisa e acesso ao usuário;
- conteúdo organizado em formulários, cartões e tabelas;
- layout adaptável para diferentes tamanhos de tela;
- separação entre estrutura, estilo e comportamento;
- preparação para integração posterior com uma API ou outro backend.

## Funcionalidades

O projeto contempla os seguintes módulos:

- autenticação de usuário;
- dashboard com indicadores gerais;
- listagem e cadastro de pacientes;
- listagem e cadastro de profissionais;
- listagem e agendamento de consultas;
- listagem e cadastro de internações;
- listagem e gerenciamento de quartos;
- consulta ao histórico do paciente;
- perfil e configurações do usuário;
- encerramento da sessão.

## Telas previstas

Com base nos wireframes do projeto, estão previstas as seguintes telas:

1. **Login**
2. **Início / Dashboard**
3. **Lista de pacientes**
4. **Cadastro de paciente**
5. **Lista de profissionais**
6. **Cadastro de profissional**
7. **Lista de consultas**
8. **Agendamento de consulta**
9. **Lista de internações**
10. **Lista de quartos**
11. **Histórico do paciente**
12. **Perfil / Configurações**

## Tecnologias utilizadas

- **HTML5** para a estrutura das páginas;
- **CSS3** para estilização e responsividade;
- **JavaScript** para interações e atualização dinâmica da interface;
- **Java + Spring Boot** para a API REST (camadas Controller, Service, Repository e Model);
- **Spring Data JPA (Hibernate)** para o acesso aos dados;
- **H2** como banco relacional, em arquivo, para persistir os dados (a justificativa da escolha está no [README do backend](backend/README.md#banco-de-dados-escolha-e-justificativa));
- **JUnit 5** para os testes automatizados das regras de negócio;
- **Git** para controle de versão;
- **GitHub** ou outro repositório Git para hospedagem e colaboração.

O frontend foi desenvolvido sem dependência obrigatória de frameworks ou bibliotecas externas.

## Estrutura do repositório

```text
hospital-management-system/
├── README.md                  este arquivo
├── backend/                   API REST (Java 21 + Spring Boot + H2)
│   ├── README.md              endpoints, regras e formato de erros
│   ├── docs/
│   │   └── diagrama-classes.md   diagrama de classes atual (Mermaid)
│   ├── pom.xml
│   └── src/
│       ├── main/java/br/pucminas/hospitalvida/
│       │   ├── config/        CORS para as telas
│       │   ├── controller/    endpoints REST
│       │   ├── dto/           corpos de requisição
│       │   ├── exception/     exceções de negócio e tratamento global de erros
│       │   ├── model/         entidades JPA e regras de domínio (enums em model/enums)
│       │   ├── repository/    interfaces Spring Data JPA
│       │   └── service/       regras de aplicação
│       ├── main/resources/    application.properties (H2 em arquivo)
│       └── test/              testes JUnit (H2 em memória)
├── telas/                     frontend (HTML, CSS e JavaScript puros)
│   ├── api.js                 função api() usada por todas as telas
│   ├── inicio/                dashboard
│   ├── pacientes/             lista e cadastro (cad_pacientes/)
│   ├── profissionais/         lista e cadastro
│   ├── consultas/             lista e agendamento (novaConsulta/)
│   ├── emergencias/           fila de emergência ordenada pela prioridade
│   ├── internacoes/           lista e nova internação (novaInternacao/)
│   ├── quartos/               lista e cadastro de quartos
│   └── historico/             histórico do paciente
└── docs/                      entregas de cada sprint
    ├── sprint1/               diagrama de classes e cartões CRC
    ├── sprint2/               divisão das partes 2 e 3 e diagrama da branch sprint2-backend
    └── sprint3/               divisão do trabalho da Sprint 3
```

Cada tela fica na própria pasta, com o `.html`, o `.css` e o `.js` juntos.

## Como executar

1. Suba a API (precisa de Java 21 e Maven):

   ```powershell
   cd backend
   mvn spring-boot:run
   ```

   Ela fica em `http://localhost:8080`. Os dados ficam salvos em `backend/data/` (pasta fora do Git).

2. Abra as telas com o **Live Server** do VS Code: clique com o botão direito em `telas/inicio/dashboard.html`
   e escolha **Open with Live Server**. As telas chamam a API pelo `telas/api.js`.

3. Para rodar os testes do backend:

   ```powershell
   cd backend
   mvn test
   ```

## Navegação entre as telas

Como as páginas estão separadas por funcionalidades, os links devem usar caminhos relativos à localização do HTML atual.

### Exemplo

Dentro de `historico/historico.html`, um link para a lista de pacientes pode ser escrito assim:

```html
<a href="../pacientes/pacientes.html">Pacientes</a>
```

Nesse caminho:

- `../` retorna da pasta `historico` para a raiz do projeto;
- `pacientes/` entra na pasta de pacientes;
- `pacientes.html` abre a página desejada.

Um exemplo de menu dentro da tela de histórico seria:

```html
<nav class="nav-list">
  <a href="../inicio/inicio.html">Início</a>
  <a href="../pacientes/pacientes.html">Pacientes</a>
  <a href="../profissionais/profissionais.html">Profissionais</a>
  <a href="../consultas/consultas.html">Consultas</a>
  <a href="../internacoes/internacoes.html">Internações</a>
  <a href="../quartos/quartos.html">Quartos</a>
  <a href="historico.html" aria-current="page">Histórico</a>
  <a href="../login/login.html">Sair</a>
</nav>
```

### Regras rápidas para os caminhos

- arquivo na mesma pasta: `pagina.html`;
- arquivo dentro de uma subpasta: `pasta/pagina.html`;
- arquivo em uma pasta paralela: `../outra-pasta/pagina.html`;
- arquivo dois níveis acima: `../../pagina.html`.

Evite espaços, acentos e letras maiúsculas nos nomes dos arquivos e diretórios. Prefira nomes como `cadastrar-paciente.html` e `historico-paciente.html`.

## Tela de histórico

A tela **Histórico do Paciente** apresenta:

- identificação do paciente;
- CPF;
- data de nascimento;
- consultas realizadas;
- profissional responsável por cada consulta;
- motivo e observações dos atendimentos;
- internações realizadas;
- datas de entrada e alta;
- quarto utilizado;
- informações complementares relevantes.

A implementação atual da tela inclui:

- pesquisa local por nome ou CPF;
- seleção entre pacientes de demonstração;
- atualização dinâmica das informações com JavaScript;
- tabelas de consultas e internações;
- mensagem para ausência de registros;
- botão para imprimir o histórico;
- menu lateral responsivo em telas menores;
- visualização em cartões no celular;
- HTML semântico e atributos básicos de acessibilidade.

Os pacientes e registros presentes no JavaScript são dados de demonstração. Eles deverão ser substituídos pelos dados retornados pelo backend.

## Integração com o backend

A API fica em `backend/` e sobe em `http://localhost:8080` com `mvn spring-boot:run`. Endpoints, regras e
formato de erros estão no [README do backend](backend/README.md); o diagrama de classes está em
[`backend/docs/diagrama-classes.md`](backend/docs/diagrama-classes.md). O material de cada sprint
está em [`docs/`](docs/): [`sprint1/`](docs/sprint1/), [`sprint2/`](docs/sprint2/) e [`sprint3/`](docs/sprint3/).

Todas as telas usam a função `api(caminho, metodo, corpo)` de `telas/api.js`, que devolve `{ ok, status, dados }`
e, em caso de erro, traz o texto da API em `dados.mensagem`. Exemplo:

```javascript
api("/internacoes").then(resposta => {
  if (resposta.ok) {
    desenharTabela(resposta.dados);
  } else {
    mostrarMensagem(resposta.dados.mensagem);
  }
});
```

Na integração, recomenda-se:

- remover os dados fictícios definidos diretamente no JavaScript;
- centralizar o endereço da API em um arquivo de configuração;
- exibir estados de carregamento, sucesso e erro;
- validar os dados no frontend e no backend;
- não armazenar senhas ou dados clínicos sensíveis no código-fonte;
- implementar autenticação e autorização por perfil;
- proteger os dados pessoais e clínicos tratados pelo sistema;
- usar HTTPS em ambientes publicados.

## Boas práticas

### Organização

- manter HTML, CSS e JavaScript bem separados;
- utilizar nomes de classes claros e consistentes;
- manter um padrão único de nomes para pastas e arquivos;
- evitar duplicação de estilos e funções;
- reutilizar componentes visuais sempre que possível.

### Acessibilidade

- associar `label` aos campos de formulário;
- utilizar textos alternativos em imagens relevantes;
- manter contraste adequado entre texto e fundo;
- permitir navegação por teclado;
- indicar visualmente a tela atual no menu;
- usar elementos HTML semânticos.

### Responsividade

- testar as telas em computador, tablet e celular;
- evitar larguras fixas que causem rolagem horizontal;
- adaptar tabelas para cartões ou blocos em telas pequenas;
- manter botões e campos confortáveis para interação por toque.

### Controle de versão

Utilize commits pequenos e descritivos. Exemplos seguindo o padrão Conventional Commits:

```text
feat: adiciona tela de histórico do paciente
feat: conecta navegação entre os módulos
fix: corrige caminho para a tela de consultas
style: ajusta responsividade do menu lateral
refactor: reorganiza dados dos pacientes no JavaScript
docs: adiciona documentação do projeto
```

## Próximos passos

- [x] Conectar todas as páginas pelo menu lateral.
- [ ] Padronizar nomes de arquivos e diretórios.
- [ ] Centralizar cores, fontes e componentes compartilhados.
- [ ] Implementar as telas restantes conforme os wireframes.
- [x] Substituir dados fictícios por dados da API (todas as telas usam `telas/api.js`).
- [ ] Implementar autenticação e encerramento real da sessão.
- [x] Adicionar validação aos formulários.
- [x] Exibir mensagens de carregamento, sucesso e erro.
- [ ] Testar a navegação em diferentes navegadores.
- [ ] Revisar acessibilidade e responsividade.
- [x] Adicionar testes automatizados (JUnit no backend).

## Observações

Este README foi elaborado a partir dos wireframes e do frontend já desenvolvido para a tela de histórico. Ajuste nomes de arquivos, comandos, rotas e tecnologias caso a estrutura final do repositório seja diferente da estrutura sugerida neste documento.

## Autor

**João Pedro Fonseca Baião**
