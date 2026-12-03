# TreinaMais

Aplicativo Android para gerenciamento de treinos físicos, que conecta profissionais de educação física e seus alunos.

## Sobre o projeto

O **TreinaMais** é o produto do Projeto Integrador do curso de Análise e Desenvolvimento de Sistemas da Escola Politécnica e de Artes da Pontifícia Universidade Católica de Goiás (PUC Goiás). Nessa atividade, cada equipe desenvolve uma aplicação móvel de média a alta complexidade, passando por todo o ciclo de desenvolvimento: requisitos, implementação, testes, documentação e distribuição.

**Objetivo:** desenvolver um aplicativo para o manejo pessoal de treinos e a interconexão com profissionais de educação física.

**Justificativa:** o TreinaMais existe para facilitar a experiência de quem pratica ou tem interesse em treino físico, oferecendo uma alternativa na palma da mão para quem quer elevar o nível da própria prática.

**Benefícios esperados:**
- centralizar a comunicação entre professor e aluno;
- reduzir o uso de papel e de planilhas soltas na montagem de treinos;
- facilitar o acompanhamento da evolução do aluno ao longo do tempo.

### Problema
Muitos professores de educação física ainda montam e repassam treinos em papel ou em planilhas soltas. Isso dificulta a comunicação com os alunos, a atualização dos treinos e o acompanhamento da evolução física.

### Solução
O professor monta treinos personalizados, com exercícios definidos por séries, repetições e carga, e os atribui a um ou mais alunos. O aluno vê os treinos atribuídos a ele e registra sua evolução física com fotos e, opcionalmente, medidas corporais, que o professor também pode acompanhar.

### Público-alvo
- Donos e administradores de academias;
- Profissionais de educação física independentes;
- Usuários e clientes de academias.

### Escopo
Aplicativo nativo exclusivamente para **Android**.

**Fora do escopo:** controle de dieta/nutrição, pagamentos, agendamento de aulas e funcionalidades de marketplace entre professores e alunos.

## Equipe

**Grupo CodeCorpus**
- João Pedro Dias Leopoldino
- Luan Felipe Goulart Cardoso Trindade
- Yuri de Sousa Silva

**Orientador:** Prof. Welington Julio Dias Rodrigues

**Cronograma:** início em 03/08/2026 · entrega final em 04/12/2026 · término em 11/12/2026

## Funcionalidades

### Todos os usuários
- Cadastro e login com escolha de perfil, **aluno** ou **professor**. O aluno informa CPF, data de nascimento e telefone; o professor, CREF e telefone.
- O acesso é controlado pelo perfil: cada um vê apenas as próprias telas e dados.
- Tela de perfil e logout. A sessão expira e pode ser renovada.

### Professor
- **Painel** com os alunos vinculados e métricas (total de alunos, alunos ativos, total de treinos).
- **Treinos:** criar, editar e excluir treinos, com exercícios definidos por séries, repetições, carga e ordem.
- **Catálogo de exercícios** vindo da API externa [ExerciseDB](https://oss.exercisedb.dev):
  - busca por nome e por parte do corpo, com paginação;
  - importa para o treino o nome, as instruções e o **GIF demonstrativo** do exercício.
- **Atribuições**, de duas formas:
  - um treino para vários alunos;
  - vários treinos para um aluno, na tela do aluno.
- **Acompanhamento do aluno:** ao tocar num aluno do painel, o professor vê o histórico de progresso dele, com fotos e medidas, somente leitura.

### Aluno
- **Painel** com os treinos atribuídos e o detalhe de cada um (exercícios, séries, repetições, carga e GIF).
- Escolha e troca do professor. O aluno tem um único professor por vez.
- **Registro de progresso:**
  - até 4 fotos tiradas com a **câmera** do aparelho;
  - peso, percentual de gordura, cintura, braço e observação.

  Os dados são opcionais. Se algum ficar em branco, o app avisa da importância deles e pede uma confirmação por gesto ("deslize para salvar") antes de enviar.
- **Histórico de progresso:** lista do registro mais recente ao mais antigo; o detalhe mostra um carrossel de fotos e as medidas.

## Situação dos requisitos

Os requisitos estão especificados na [EOR](Docs e Entrega/EOR-TreinaMais-V2.docx).

### Requisitos funcionais

| Ref. | Requisito | Prioridade | Situação |
|---|---|---|---|
| RF01 | Cadastro e login com seleção de perfil | Obrigatório | ✅ Implementado |
| RF02 | Autenticação com controle de acesso por perfil | Obrigatório | ✅ Implementado |
| RF03 | CRUD de treino pelo professor | Obrigatório | ✅ Implementado |
| RF04 | CRUD de exercícios do treino (séries, repetições, carga) | Obrigatório | ✅ Implementado |
| RF05 | Pesquisa e importação de exercícios da API externa (nome, instruções, GIF) | Obrigatório | ✅ Implementado |
| RF06 | Associar um treino a um ou mais alunos | Obrigatório | ✅ Implementado |
| RF07 | Aluno visualiza seus treinos | Obrigatório | ✅ Implementado |
| RF08 | Aluno marca séries/exercícios/treino como concluído | Desejável | ⏳ Pendente |
| RF09 | Sincronização entre base local e servidor, com dados offline | Obrigatório | ⚠️ Parcial: apenas os GIFs ficam disponíveis offline (cache em disco); os demais dados dependem do servidor |
| RF10 | Fotos de evolução com a câmera | Obrigatório | ✅ Implementado (opcionais, até 4 por registro) |
| RF11 | Dados de avaliação física ao longo do tempo | Desejável | ✅ Implementado, com histórico visível também ao professor |
| RF12 | Notificação/lembrete do treino do dia | Opcional | ⏳ Pendente |
| RF13 | Opção de pular a confirmação sobre dados de evolução não inseridos | Desejável | ✅ Implementado |

### Regras de negócio

| Ref. | Regra | Situação |
|---|---|---|
| RN1.1 | Senha com limite de 16 caracteres | ⚠️ Hoje é exigido apenas o mínimo de 6 caracteres; o limite máximo não é aplicado |
| RN3.1 | Só professores criam, editam ou excluem treinos e exercícios | ✅ Garantido no servidor; o professor só altera os próprios treinos |
| RN4.1 | Treinos sem exercícios não podem ser salvos | ✅ |
| RN4.2 | Séries e repetições maiores que zero | ⚠️ Séries > 0 é validado; repetições são texto livre (ex.: "10-12") e só é exigido que estejam preenchidas |
| RN7.1 | Um único professor por aluno, com vínculo alterável | ✅ |
| RN7.2 | O aluno só vê os treinos associados a ele | ✅ |
| RN10 | Fotos de progresso opcionais | ✅ |
| RN11.1–11.2 | Dados opcionais, com diálogo explicando a importância deles | ✅ |
| RN11.3 | Confirmar a ausência de dados deslizando um controle de confirmação ("deslize para salvar") | ✅ (`DeslizarParaConfirmarView`) |

Além disso, as fotos só podem ser baixadas pelo próprio aluno e pelo seu professor, e o e-mail é único por usuário.

## Arquitetura

Sistema **cliente–servidor**: o app Android é um cliente leve e todas as regras de negócio ficam no backend.

```
 App Android (Java)
      │  REST/JSON + token JWT
      ▼
 Backend Spring Boot ──► PostgreSQL       (dados)
      │              ──► Silo (MinIO)     (fotos de progresso)
      └──────────────► ExerciseDB (API externa, com cache no banco)
```

- **Backend:** arquitetura em camadas (Controlador → Serviço → Repositório), entidades JPA e DTOs separados, Spring Security com JWT e sessões registradas no banco (logout/revogação), e tratamento de erros centralizado.
- **App Android:** telas organizadas por funcionalidade. A EOR prevê o padrão MVC (RSIS1), e o app começou assim, com a lógica nas Activities. Ele está migrando para **MVVM** (`ViewModel` + `LiveData`): as telas de Catálogo, Atribuições, Detalhe do aluno e Histórico de progresso já usam o novo padrão, e as demais ainda seguem o modelo original.

### Destaques de implementação
- **Catálogo resiliente:** o backend guarda os exercícios consultados no PostgreSQL (validade de 24 h). Quando a ExerciseDB falha ou limita as requisições, ele responde a partir desse cache e espera 60 s antes de tentar a API de novo.
- **Cache de GIFs** em memória e em disco no app: cada GIF é baixado uma vez por aparelho e continua disponível offline.
- **Fotos fora do banco:** as imagens vão para o Silo, um armazenamento de objetos compatível com S3, e o PostgreSQL guarda só os metadados. O app redimensiona as fotos e gera miniaturas antes de enviar.
- **Sessão segura:** o token fica em preferências criptografadas, e uma resposta 401 do servidor leva o app de volta ao login automaticamente.

## Tecnologias

| Área | Tecnologias |
|---|---|
| App | Android (mín. Android 8.0 / API 26, alvo API 35), Java 11, layouts XML + ViewBinding, Material Components 3 |
| Bibliotecas do app | Retrofit, OkHttp, Gson, AndroidX Lifecycle (ViewModel/LiveData), RecyclerView, Room, Security Crypto |
| Backend | Java 21, Spring Boot 3.3 (Web, Security, Data JPA, Validation), JJWT, cliente MinIO |
| Banco de dados | PostgreSQL 16 (H2 em memória no perfil `dev`) |
| Fotos | Silo (derivado do MinIO, compatível com S3) |
| API externa | ExerciseDB |
| Infraestrutura local | Docker Compose (PostgreSQL, pgAdmin, Silo) |
| Ferramentas | Android Studio, Gradle, Maven, Git/GitHub |
| Testes | JUnit + Mockito (backend), JUnit (app) |

## Estrutura do repositório

```
TreinaMais/
├── app/                  app Android (pacote pucgoedu.treinamais)
│   └── src/main/java/pucgoedu/treinamais/
│       ├── network/      cliente Retrofit e DTOs da API
│       ├── security/     sessão do usuário
│       ├── localModel/   banco local (Room)
│       ├── util/         utilitários (cache de GIFs, formatação)
│       └── view/         telas por funcionalidade: common, aluno, professor, treino, catalogo, progresso
├── backend/              API REST em Spring Boot
│   └── src/main/java/pucgoedu/treinamais/
│       ├── controller/  service/  repository/  model/  dto/
│       ├── security/     JWT e sessões
│       ├── client/       cliente da ExerciseDB
│       └── config/  exception/
├── docs/                 documentação do projeto
├── compose.yaml          PostgreSQL, pgAdmin e Silo para desenvolvimento
├── init.sql              criação das tabelas (executado pelo container do PostgreSQL)
├── .env.example          modelo das variáveis de ambiente
└── contas-teste.md       contas de teste do ambiente local
```

## Como executar (ambiente local)

### Pré-requisitos
- JDK 21 (backend) e Android Studio (app);
- Docker com Docker Compose;
- Um emulador Android ou um aparelho com Android 8.0 ou superior.

### 1. Variáveis de ambiente e serviços
```bash
cp .env.example .env        # ajuste usuário/senha se quiser (a senha precisa de 8+ caracteres)
docker compose up -d        # sobe PostgreSQL (5432), pgAdmin (5050) e Silo (9000/9001)
```

### 2. Backend
```bash
cd backend
./mvnw spring-boot:run      # no Windows: mvnw.cmd spring-boot:run
```
A API sobe em `http://localhost:8081`. O perfil padrão é `prod`, que usa o PostgreSQL do Docker; o perfil `dev` usa um H2 em memória.

### 3. App
Abra a pasta raiz no Android Studio e execute o módulo `app`.
- **Emulador:** o app acessa o backend em `10.0.2.2:8081` automaticamente.
- **Aparelho físico (USB):** redirecione a porta antes de abrir o app:
  ```bash
  adb reverse tcp:8081 tcp:8081
  ```

### 4. Contas de teste
As contas do ambiente local (aluno e professores) estão em [`contas-teste.md`](contas-teste.md).

### Testes
```bash
./gradlew :app:testDebugUnitTest     # app
cd backend && ./mvnw test            # backend
```

## Documentação

| Documento | Descrição |
|---|---|
| [Termo de Abertura](Docs e Entrega/TermoDeAberturaV2.docx) | Objetivos, escopo, justificativa, público-alvo, equipe e cronograma |
| [Especificação de Objetivos e Requisitos (EOR)](Docs e Entrega/EOR-TreinaMais-V2.docx) | Requisitos funcionais, regras de negócio e requisitos não funcionais |

## Próximos passos
- Implementar os requisitos pendentes: marcação de treino concluído (RF08), funcionamento offline com sincronização (RF09) e lembrete diário (RF12).
- Aplicar o limite de 16 caracteres na senha (RN1.1) e alinhar a regra de repetições (RN4.2) entre a EOR e o código.
- Concluir a migração do app para MVVM e adicionar uma camada de repositórios.
- No backend, adotar migrações versionadas do banco (Flyway).

---

Claude Code foi utilizado em auxílio à produção de códigos e documentação.
