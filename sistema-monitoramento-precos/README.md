# Sistema de Monitoramento de Preços, Estoque e Compras

Projeto desenvolvido para a **Disciplina de DevOps (AV2)** — **UNIESP Sistemas para Internet** (Prof. Jonas Bernardino).

Sistema completo para gestão de catálogo de produtos, fornecedores, importação automatizada de tabelas de preços em **PDF**, detecção de duplicidade por hash SHA-256, conferência prévia, associação manual e automática (por referência + unidade + embalagem), comparação histórica com classificação de variação (`AUMENTOU`, `DIMINUIU`, `SEM ALTERAÇÃO`, `NOVO`, `PENDENTE`), logs de auditoria e indicadores de reposição e margem.

---

## 1. Arquitetura e Tecnologias

- **Back-end:** Java 21, Spring Boot 3.3, Spring Data JPA, Apache PDFBox (extração de PDF), Maven.
- **Banco de Dados:** PostgreSQL 16 (produção/Docker) e H2 em memória (execução local rápida e testes automatizados).
- **Front-end:** React 18, TypeScript, Vite, Lucide Icons, Nginx (reverse proxy para `/api`).
- **DevOps & Qualidade:** Docker, Docker Compose, GitHub Actions CI (`ci.yml`), configuração via variáveis de ambiente (`.env`), testes automatizados JUnit 5 + Vitest.

---

## 2. Requisitos

Para rodar via **Docker (recomendado)**:
- Docker Engine 24+ e Docker Compose v2+

Para rodar **localmente sem Docker**:
- Java JDK 21+ e Apache Maven 3.9+
- Node.js 20+ e npm 10+

---

## 3. Como Executar o Projeto

### Opção A: Via Docker Compose (Ambiente Completo)

1. Copie o arquivo de variáveis de ambiente (opcional, pois há valores padrão):
   ```bash
   cp .env.example .env
   ```
2. Suba os containers (PostgreSQL + Back-end + Front-end):
   ```bash
   docker compose up --build -d
   ```
3. Acesse a aplicação no navegador:
   - **Interface Web (Front-end):** [http://localhost:3000](http://localhost:3000)
   - **API REST (Back-end):** [http://localhost:8080/api/products](http://localhost:8080/api/products)

Para encerrar os containers:
```bash
docker compose down
```

### Opção B: Execução Local (Modo Desenvolvimento)

1. **Back-end** (usa H2 em memória automaticamente se não houver PostgreSQL configurado):
   ```bash
   cd backend
   mvn spring-boot:run
   ```
2. **Front-end** (em outro terminal):
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Acesse [http://localhost:5173](http://localhost:5173).

---

## 4. Como Executar os Testes Automatizados (TS-03)

### Back-end (JUnit 5 + Spring Boot Test)
```bash
cd backend
mvn test
```
Os testes cobrem todos os cenários críticos exigidos no backlog:
- Aumento de preço (`AUMENTOU`) com cálculo de diferença e variação percentual;
- Redução de preço (`DIMINUIU`);
- Igualdade de preço (`SEM_ALTERACAO`);
- Primeira ocorrência (`NOVO`) sem cálculo de percentual;
- Preço zero ou ausente (`PENDENTE`) sem contaminar o histórico válido;
- Associação pendente (`PENDENTE`) e associação automática segura (`US-09` e `US-10`);
- Comparação com último preço válido quando o item ficou ausente em importação intermediária (`US-12`);
- Bloqueio de reimportação duplicada por hash SHA-256 (`US-06`) e rejeição de arquivo não-PDF (`US-05`);
- Registro de falha parcial de extração (`US-16`) e logs rastreáveis (`US-17`).

### Front-end (Vitest)
```bash
cd frontend
npm install
npm test -- --run
```

---

## 5. Pipeline CI/CD (GitHub Actions - TS-04)

O workflow `.github/workflows/ci.yml` é disparado automaticamente em `push` e `pull_request` nas branches `main` e `develop`:
1. **backend-build-and-test:** executa `mvn -B test` e `mvn -B package -DskipTests`.
2. **frontend-build-and-test:** executa `npm install`, `npm test -- --run` e `npm run build`.
3. **docker-compose-validate:** valida a sintaxe do `docker-compose.yml`.

Qualquer falha nos testes ou no build reprova automaticamente a pipeline.

---

## 6. Roteiro de Demonstração (Arquivos PDF de Exemplo Inclusos)

Na pasta `samples/` do projeto há 3 arquivos PDF prontos para testar todo o fluxo:
1. `samples/tabela_fornecedor_jan.pdf` — Primeira importação (itens classificados como `NOVO`, inclui um item com preço `0,00` marcado como `PENDENTE` e um item novo para associação manual).
2. `samples/tabela_fornecedor_fev.pdf` — Segunda importação do mesmo fornecedor (demonstra `AUMENTOU`, `DIMINUIU`, `SEM ALTERAÇÃO` e associação automática salva da importação anterior).
3. `samples/tabela_com_falha_parcial.pdf` — Demonstra registro de falha parcial (`US-16`) com linhas malformadas sinalizadas nos logs.

**Passo a passo:**
1. Inicie o sistema (`docker compose up --build`).
2. O sistema já inicia com produtos e fornecedores de exemplo cadastrados (você também pode cadastrar novos em **Produtos** e **Fornecedores**).
3. Vá em **Importar PDF**, selecione o fornecedor **Distribuidora Alfa Ltda** e envie `samples/tabela_fornecedor_jan.pdf`.
4. Confira a prévia extraída, associe manualmente o item pendente a um produto interno e clique em **Concluir Importação**.
5. Tente reenviar o mesmo arquivo `tabela_fornecedor_jan.pdf` para verificar o bloqueio por duplicidade (SHA-256).
6. Envie `samples/tabela_fornecedor_fev.pdf` para visualizar o comparativo completo de preços, setas/ícones de variação e sugestões de revisão de preço de venda.
