# 🏫 Sistema de Gestão de Arquivos - Escola Quilombola

![Java](https://img.shields.io/badge/java-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring](https://img.shields.io/badge/spring-%236DB33F.svg?style=for-the-badge&logo=spring&logoColor=white)
![Postgres](https://img.shields.io/badge/postgres-%23316192.svg?style=for-the-badge&logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/docker-%230db7ed.svg?style=for-the-badge&logo=docker&logoColor=white)
![Thymeleaf](https://img.shields.io/badge/Thymeleaf-%23005F0F.svg?style=for-the-badge&logo=Thymeleaf&logoColor=white)
![Bootstrap](https://img.shields.io/badge/bootstrap-%238511FA.svg?style=for-the-badge&logo=bootstrap&logoColor=white)

> Sistema desenvolvido para a **Escola Municipal Quilombola Prof.ª Anísia Maria Rodrigues** para organizar, digitalizar e facilitar a consulta de pastas de alunos inativos.

---

## 📖 Sobre o Projeto

Este projeto é uma aplicação **Full Stack** robusta desenvolvida para resolver o problema de gestão de arquivos físicos. O sistema permite cadastrar alunos inativos, gerando um ID único que corresponde à pasta física no arquivo morto, facilitando a localização e organização.

A aplicação conta com uma identidade visual personalizada, respeitando as cores e a cultura da escola, e possui sistema de login seguro.

---

## ✨ Funcionalidades Principais

* **🔐 Segurança Completa:** Autenticação via Login e Senha (Spring Security).
* **📂 CRUD Completo:** Cadastro, Listagem, Edição e Exclusão de alunos.
* **🔍 Busca Inteligente:** Pesquisa unificada por **Nome**, **CPF** ou **Data de Nascimento**.
* **📄 Relatórios em PDF:** Geração automática de relatórios listando todos os alunos arquivados.
* **⚡ Importação de Dados Legados:** Rotina opcional que lê um CSV externo (configurado em `CARGA_INICIAL_ARQUIVO`, fora do repositório) e popula o banco de dados, mantendo a numeração das pastas físicas. Dados pessoais reais de alunos nunca devem ser versionados; `dados-iniciais.exemplo.csv` contém apenas registros fictícios.
* **🚀 Paginação:** Navegação otimizada para milhares de registros.
* **✅ Validações:** Verificação de CPF válido e campos obrigatórios.
* **🎨 Identidade Visual:** Interface moderna e responsiva com tema Quilombola, modo escuro e atalho de busca (`/`).
* **📊 Painel do Arquivo:** Total de pastas, aniversariantes do mês, próximo número de pasta e arquivamentos recentes.
* **🧾 Ficha do Aluno:** Página de detalhes com idade, copiar CPF e impressão da ficha.
* **⬇️ Exportação CSV:** Exporta o resultado da busca atual para planilha, além do relatório em PDF.
* **↕️ Ordenação e Paginação:** Ordena por pasta, nome, nascimento ou mais recentes, com 10, 20 ou 50 itens por página.
* **🐳 Containerização:** Pronto para rodar em qualquer lugar com Docker e Docker Compose.

---

## 🛠️ Tecnologias Utilizadas

* **Backend:** Java 17, Spring Boot 3.3, Spring Data JPA, Spring Security.
* **Frontend:** Thymeleaf, HTML5, CSS3, Bootstrap 5.
* **Banco de Dados:** PostgreSQL (Produção), H2 (Desenvolvimento).
* **Ferramentas:** Maven, Docker, Docker Compose, Git.
* **Libs Extras:** OpenPDF (Relatórios), OpenCSV (Importação de Dados).

---

## 📸 Screenshots

|                               Tela de Login                               |                    Lista de Alunos (Tela principal)                    |
|:-------------------------------------------------------------------------:|:----------------------------------------------------------------------:|
| ![Login](src/main/resources/static/img/telaLogin.png) <br> *(Exemplo 01)* | ![Lista](src/main/resources/static/img/tela01.png) <br> *(Exemplo 02)* |

---

## 🚀 Como Rodar o Projeto Localmente

### Pré-requisitos
* Java 17 JDK
* Maven
* Docker (Opcional, mas recomendado para o Banco de Dados)

### Passo a Passo

1.  **Clone o repositório:**
    ```bash
    git clone https://github.com/morpheolinkin/InactiveArchive.git
    cd InactiveArchive
    ```

2.  **Configure as variáveis de ambiente:**
    ```bash
    cp .env.example .env
    # edite o .env e defina senhas reais (ele não é versionado)
    ```

3.  **Suba o Banco de Dados (via Docker):**
    ```bash
    docker compose --env-file .env up -d
    ```

4.  **Execute a Aplicação:**
    ```bash
    export APP_ADMIN_PASSWORD='<defina-uma-senha-forte>'
    mvn spring-boot:run
    ```
    *A aplicação iniciará na porta `8080`.*

5.  **Acesse no Navegador:**
    * URL: `http://localhost:8080/alunos`

### 🔑 Acesso

Não há usuário ou senha padrão no código. Defina as credenciais do administrador
por variáveis de ambiente antes de iniciar a aplicação:

```bash
export APP_ADMIN_USERNAME=admin
export APP_ADMIN_PASSWORD='<defina-uma-senha-forte>'
```

Veja `.env.example` para todas as variáveis. Nunca versione o arquivo `.env`
nem senhas reais neste repositório.

---

## ☁️ Deploy (Produção)

O projeto está configurado com **Dockerfile** otimizado para nuvem.
Atualmente, pode ser hospedado em serviços como **Render**, **Railway** ou **AWS**.

### Variáveis de Ambiente Necessárias (Prod):
* `SPRING_PROFILES_ACTIVE`: `prod`
* `SPRING_DATASOURCE_URL`: `jdbc:postgresql://HOST:PORT/DB_NAME`
* `SPRING_DATASOURCE_USERNAME`: `seu_usuario`
* `SPRING_DATASOURCE_PASSWORD`: `sua_senha`
* `APP_ADMIN_USERNAME`: usuário administrador
* `APP_ADMIN_PASSWORD`: senha do administrador (obrigatória; sem ela a aplicação não inicia)
* `CARGA_INICIAL_ARQUIVO`: caminho opcional para o CSV real de importação, fora do repositório

---
## 📐 Arquitetura do Sistema

Abaixo, o fluxo simplificado de como o sistema processa um cadastro:
```mermaid
graph TD
    User((Usuário)) -->|Acessa /alunos| Controller[AlunoController]
    Controller -->|Chama| Service[AlunoService]
    
    subgraph Regras de Negócio
    Service -->|Verifica CPF| Repo[AlunoRepository]
    Service -->|Valida Data| Util[Conversor Data]
    end
    
    Repo -->|SQL| DB[(PostgreSQL)]
    
    DB -->|Retorna Dados| Repo
    Repo -->|Entidades| Service
    Service -->|Lista Paginada| Controller
    Controller -->|Renderiza HTML| View[Thymeleaf Templates]
    View -->|Página Web| User
```

## 👨‍💻 Desenvolvedor

<table>
  <tr>
    <td text-align="center">
      <a href="https://linkedin.com/in/jefferson-morpheus">
        <img src="src/main/resources/static/img/jeff.png" width="120px;" alt="Foto do Jefferson" height="150px;"/><br>
        <sub>
          <b>Jefferson Medeiros da Silva</b>
        </sub>
      </a>
    </td>
  </tr>
</table>

Feito com ❤️ e Java.

[![LinkedIn](https://img.shields.io/badge/LinkedIn-0077B5?style=for-the-badge&logo=linkedin&logoColor=white)](https://linkedin.com/in/jefferson-morpheus)
