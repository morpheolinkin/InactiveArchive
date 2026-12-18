# Rodar o InactiveArchive num PC da escola (banco no Neon)

Arquitetura: a aplicação roda **localmente** (sempre ligada, sem o "sono" do
Render gratuito) e o banco continua no **Neon**, com os dados atuais.
**Não é preciso descartar nem reimportar nada** — basta apontar a aplicação
para o mesmo banco. A importação do Excel (seção 6) é só um plano B.

```
PC da secretaria ── Docker ──> InactiveArchive :8080 ── internet (TLS) ──> Neon (PostgreSQL)
        ▲
        └── acesso pela rede local ou via Tailscale (privado)
```

## 1. Pré-requisitos no PC

- **Docker Desktop** (Windows) ou Docker Engine + Compose (Linux), configurado
  para iniciar com o sistema.
- PC ligado no horário de uso, **suspensão/hibernação desativada**
  (Windows: Configurações → Sistema → Energia → "Suspender: Nunca" com o PC na tomada).
- Ideal: IP fixo na rede da escola (reserva no roteador ou IP manual),
  para o endereço de acesso não mudar.

## 2. Configurar as credenciais

```bash
cp .env.local.example .env   # no Windows, copie e renomeie manualmente
```

Preencha o `.env`:

- `APP_ADMIN_PASSWORD`: uma senha **nova** para o login da aplicação
  (a antiga já esteve exposta no repositório; não reutilize).
- `SPRING_DATASOURCE_*`: dados de conexão do Neon
  (painel do Neon → **Connect** → use a connection string *Pooled*).
  A URL JDBC fica assim:
  `jdbc:postgresql://<host>/<banco>?sslmode=require`
- `CARGA_INICIAL_ARQUIVO`: deixe **vazio** (os dados já estão no Neon).

> O `.env` nunca deve ser versionado nem compartilhado. O `.gitignore` já o protege.

## 3. Subir a aplicação

```bash
docker compose -f docker-compose.local.yml up -d --build
docker compose -f docker-compose.local.yml logs -f   # acompanhar a subida
```

No Windows, também dá para dar dois cliques em `scripts/iniciar-local.bat`.

Acesse `http://localhost:8080` no próprio PC ou
`http://IP-DO-PC:8080` de outro computador da rede da escola.
O container reinicia sozinho (`restart: unless-stopped`) quando o PC liga,
desde que o Docker inicie com o sistema.

Para atualizar depois de um novo merge na `master`:

```bash
git pull
docker compose -f docker-compose.local.yml up -d --build
```

## 4. Acesso de fora da escola (opcional)

**Recomendado: Tailscale** (grátis para uso pessoal, rede privada):

1. Instale o Tailscale no PC da escola e nos aparelhos de quem precisa acessar.
2. Entre com a mesma conta em todos.
3. Acesse `http://<nome-do-pc-na-tailnet>:8080` de qualquer lugar.

Nada fica exposto na internet pública — importante porque há dados de alunos.

Alternativa: **Cloudflare Tunnel** publica um endereço HTTPS na internet.
Só use com Cloudflare Access (login antes de chegar à aplicação) e domínio próprio;
sem isso, qualquer pessoa alcança a tela de login.

## 5. Backup

- O Neon mantém histórico/restauração pontual conforme o plano; confira no painel.
- Periodicamente, use **Exportar CSV** na própria aplicação e guarde o arquivo
  fora do PC (nuvem da escola/pendrive). Ele contém dados pessoais: trate como documento sigiloso.
- A planilha Excel original também é uma cópia de segurança dos dados-base.

## 6. Plano B: recriar os dados a partir do Excel

Só se um dia o banco estiver vazio/perdido. A carga inicial só roda com o
banco vazio e gera CPFs fictícios (a planilha não tem CPF).

```bash
pip install openpyxl
python scripts/converter-excel.py alunos.xlsx
# gera dados-iniciais.local.csv e lista as linhas inválidas para correção
```

Depois, monte o CSV no container e aponte a variável no `.env`:

```yaml
# em docker-compose.local.yml, dentro de app:
    volumes:
      - ./dados-iniciais.local.csv:/app/dados-iniciais.local.csv:ro
```

```dotenv
CARGA_INICIAL_ARQUIVO=/app/dados-iniciais.local.csv
```

Suba a aplicação uma vez, confira o total importado nos logs e na tela,
e **volte `CARGA_INICIAL_ARQUIVO` para vazio**.

## 7. Problemas comuns

| Sintoma | Causa provável |
|---|---|
| `APP_ADMIN_PASSWORD` não definida / app não sobe | `.env` ausente ou incompleto |
| Erro de conexão com o banco | URL/usuário/senha do Neon errados, ou sem internet no PC |
| Demora na primeira consulta após horas parado | O Neon gratuito suspende o banco ocioso; a primeira conexão acorda em poucos segundos (bem menos que o Render) |
| Outros PCs não acessam | Firewall do Windows bloqueando a porta 8080, ou IP do PC mudou |
| App fora do ar de manhã | PC desligado/suspenso ou Docker não iniciou com o sistema |
