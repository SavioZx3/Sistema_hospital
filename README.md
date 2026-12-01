# 🏥 Sistema Hospitalar

Sistema de gerenciamento hospitalar desenvolvido em Java como projeto acadêmico da disciplina de **Engenharia de Software**.

O sistema permite o gerenciamento de usuários e atividades hospitalares, incluindo consultas médicas, pacientes, médicos, recepcionistas e informações relacionadas ao atendimento.

<p align="center">

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Maven](https://img.shields.io/badge/Maven-Build-blue?logo=apachemaven)
![Gson](https://img.shields.io/badge/Persist%C3%AAncia-JSON-green)
![Status](https://img.shields.io/badge/Status-Acad%C3%AAmico-lightgrey)

</p>

---

## 📋 Índice

- [Sobre o projeto](#-sobre-o-projeto)
- [Tecnologias](#-tecnologias-utilizadas)
- [Persistência de dados](#-persistência-de-dados)
- [Pré-requisitos](#-pré-requisitos)
- [Como executar](#-como-executar)
- [Credenciais de teste](#-credenciais-de-teste)
- [Estrutura do projeto](#-estrutura-do-projeto)
- [Observações](#-observações)

---

## 📌 Sobre o projeto

O Sistema Hospitalar foi desenvolvido com o objetivo de aplicar conceitos de Engenharia de Software, padrões de projeto e testes de software em uma aplicação desktop.

A aplicação possui diferentes perfis de usuário, permitindo que as funcionalidades sejam acessadas de acordo com o tipo de usuário autenticado.

---

## 🛠️ Tecnologias utilizadas

| Tecnologia | Utilização |
|---|---|
| Java 17 | Linguagem de programação |
| Maven | Gerenciamento de dependências e compilação |
| Gson | Serialização e desserialização dos dados em JSON |
| JUnit 5 | Testes automatizados |

---

## ⚙️ Pré-requisitos

Antes de executar o projeto, certifique-se de possuir as seguintes ferramentas instaladas:

- **JDK 17**
- **Apache Maven 3.8 ou superior**
- Git (opcional)

Verifique as instalações utilizando:

```bash
java -version
```

```bash
mvn -version
```

Certifique-se de que o Maven está utilizando o Java 17.

---

## 🚀 Como executar

### 1. Clonar o repositório

```bash
git clone https://github.com/SavioZx3/Sistema_hospital.git
```

### 2. Entrar no diretório do projeto

```bash
cd Sistema_hospital/Hospital
```

> Os comandos Maven devem ser executados dentro da pasta `Hospital`, onde se encontra o arquivo `pom.xml`.

### 3. Compilar o projeto

```bash
mvn clean install
```

Esse comando realiza a limpeza dos arquivos de compilação anteriores, compila o projeto e executa as etapas de build configuradas.

### 4. Executar a aplicação

```bash
mvn exec:java
```

Após a execução, a tela de login do sistema será apresentada.

---

## 🔐 Credenciais de teste

Para facilitar a avaliação e a utilização do sistema, existem usuários padrão criados automaticamente na primeira inicialização.

### 👨‍⚕️ Médico

| Campo | Credencial |
|---|---|
| E-mail | `med@hospital.com` |
| CPF | `00000000000` |
| Senha | `1234` |

### 🧑 Paciente

| Campo | Credencial |
|---|---|
| E-mail | `pac@hospital.com` |
| CPF | `11111111111` |
| Senha | `1234` |

### 🧑‍💼 Recepcionista

| Campo | Credencial |
|---|---|
| E-mail | `recep@hospital.com` |
| CPF | `22222222222` |
| Senha | `1234` |

> **Atenção:** as credenciais acima são destinadas exclusivamente à utilização e avaliação do projeto.

---

## 📁 Estrutura do projeto

A aplicação está organizada em módulos e pacotes que separam responsabilidades:

```text
Hospital/
├── pom.xml
├── src/
│   ├── main/
│   │   └── java/
│   │       └── ufjf/dcc025/hospital/
│   │           ├── app/
│   │           ├── application/
│   │           ├── domain/
│   │           ├── infrastructure/
│   │           ├── presentation/
│   │           └── exception/
│   └── test/
│       └── java/
└── database/
    └── hospital_dados.json
```

| Pacote | Responsabilidade |
|---|---|
| `app` | Inicialização da aplicação |
| `application` | Coordenação e funcionalidades da aplicação |
| `domain` | Entidades e regras de domínio |
| `infrastructure` | Recursos de infraestrutura, incluindo persistência |
| `presentation` | Interface e interação com o usuário |
| `exception` | Exceções utilizadas pelo sistema |

---

## ℹ️ Observações

- O projeto foi desenvolvido para execução local.
- Os dados são armazenados localmente em arquivos JSON.
- O arquivo de persistência é gerado automaticamente na primeira execução.
- Os usuários padrão são destinados aos testes e à avaliação acadêmica.
- Por decisão do projeto acadêmico, o CPF é validado apenas pelo formato. O sistema aceita sequências repetidas e CPFs com dígitos verificadores fictícios para facilitar a criação de dados de teste. O CPF é armazenado com 11 dígitos e permanece fixo após o cadastro porque identifica o usuário nos vínculos de consultas e documentos.


---

## 🎓 Contexto acadêmico

Projeto desenvolvido para a disciplina de **Engenharia de Software**, com foco na aplicação prática de conceitos padrões de projeto e testes de software.

