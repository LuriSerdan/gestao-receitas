# Gestão de Receitas Culinárias

Aplicação web com API REST para cadastrar receitas, ingredientes e categorias, calcular o custo das
receitas, definir a margem de lucro e obter o preço de venda sugerido, com autenticação de usuários,
dashboard e relatórios.

Projeto acadêmico da disciplina **Desenvolvimento Web 3**.

---

## Sumário

1. [Tecnologias](#tecnologias)
2. [Requisitos](#requisitos)
3. [Configuração do banco de dados](#configuração-do-banco-de-dados)
4. [Variáveis de ambiente](#variáveis-de-ambiente)
5. [Como executar](#como-executar)
6. [Usuário inicial](#usuário-inicial)
7. [Testes automatizados](#testes-automatizados)
8. [Arquitetura em camadas](#arquitetura-em-camadas)
9. [Modelo de dados](#modelo-de-dados)
10. [Regras de cálculo](#regras-de-cálculo)
11. [Páginas e endpoints](#páginas-e-endpoints)
12. [Segurança](#segurança)
13. [Publicação na web (Render + TiDB Cloud)](#publicação-na-web-render--tidb-cloud)
14. [Roteiro de demonstração](#roteiro-de-demonstração)
15. [Solução de problemas](#solução-de-problemas)

---

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 3.5.16 (Spring Web, Spring Data JPA, Spring Security, Bean Validation) |
| Build | Maven (com Maven Wrapper: `mvnw` / `mvnw.cmd`) |
| Banco de dados | MySQL 8 ou MariaDB (XAMPP) |
| Interface | Thymeleaf, HTML5, CSS3, JavaScript, Bootstrap 5.3, Bootstrap Icons, Chart.js 4 |
| Senhas | BCrypt |
| Testes | JUnit 5, Mockito, AssertJ, MockMvc, Spring Security Test, H2 (somente nos testes) |

As versões das bibliotecas Java são gerenciadas pelo Spring Boot (nenhuma versão fixa no `pom.xml`),
o que garante compatibilidade entre elas.

## Requisitos

- **JDK 21** (por exemplo, Eclipse Temurin 21). Confira com `java -version`.
- **MySQL 8** ou **XAMPP** (MySQL/MariaDB) rodando na porta 3306.
- **IntelliJ IDEA** (Community ou Ultimate) ou apenas um terminal. Não é preciso instalar o Maven:
  o projeto usa o Maven Wrapper.
- **Internet** no navegador: Bootstrap, ícones, fonte e Chart.js são carregados por CDN.

## Configuração do banco de dados

### Opção A — XAMPP (mais simples)

1. Abra o **XAMPP Control Panel** e clique em **Start** no módulo **MySQL**.
2. Pronto: o XAMPP usa `root` sem senha na porta 3306, que é o padrão da aplicação.
   O banco `gestao_receitas` é criado automaticamente na primeira execução
   (`createDatabaseIfNotExist=true`).

> O XAMPP usa **MariaDB**, compatível com o MySQL para este projeto. O Hibernate pode mostrar um aviso
> de versão do banco no console; é apenas um aviso.

### Opção B — MySQL Server com usuário próprio

No MySQL Workbench, phpMyAdmin ou MySQL Command Line Client:

```sql
CREATE DATABASE IF NOT EXISTS gestao_receitas
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'gestao_app'@'localhost' IDENTIFIED BY 'TroqueEstaSenha123!';
GRANT ALL PRIVILEGES ON gestao_receitas.* TO 'gestao_app'@'localhost';
FLUSH PRIVILEGES;
```

Depois informe `DB_USERNAME=gestao_app` e `DB_PASSWORD=...` (veja a próxima seção).

### Criação das tabelas e carga inicial

- As tabelas são criadas e atualizadas pelo Hibernate (`spring.jpa.hibernate.ddl-auto=update`).
- Na primeira execução é feita a **carga inicial**: 7 categorias e 18 ingredientes com preço,
  quantidade e unidade de compra. A carga é registrada na tabela `cargas_iniciais` e **não se repete**
  ao reiniciar; itens iniciais editados ou excluídos não são recriados.

Tabelas esperadas: `usuarios`, `categorias`, `ingredientes`, `receitas`, `receita_ingredientes`,
`cargas_iniciais`.

## Variáveis de ambiente

Nenhuma credencial fica no código. Todas têm um valor padrão para desenvolvimento local.

| Variável | Padrão | Descrição |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/gestao_receitas?createDatabaseIfNotExist=true&serverTimezone=America/Sao_Paulo` | Endereço JDBC do banco |
| `DB_USERNAME` | `root` | Usuário do banco |
| `DB_PASSWORD` | *(vazio)* | Senha do banco |
| `ADMIN_EMAIL` | *(vazio)* | Opcional: e-mail do primeiro administrador (o normal é usar a tela de primeiro acesso) |
| `ADMIN_SENHA` | *(vazio)* | Opcional: senha do primeiro administrador (8 a 72 caracteres) |
| `ADMIN_NOME` | `Administrador` | Opcional: nome do primeiro administrador |
| `DB_POOL_SIZE` | `5` | Máximo de conexões abertas com o banco |
| `PORT` | `8080` | Porta HTTP |
| `SHOW_SQL` | `false` | `true` mostra no console os comandos SQL gerados |
| `SESSION_COOKIE_SECURE` | `false` | `true` em produção com HTTPS |

**No IntelliJ:** Run → Edit Configurations → `GestaoReceitasApplication` → *Environment variables*,
por exemplo:

```
DB_PASSWORD=minhaSenha
```

**No terminal do Windows (PowerShell):**

```powershell
$env:DB_PASSWORD="minhaSenha"; .\mvnw.cmd spring-boot:run
```

## Como executar

### Pelo IntelliJ

1. **File → Open** e selecione a pasta do projeto (o IntelliJ reconhece o `pom.xml`).
2. **File → Project Structure → SDK**: selecione o JDK 21.
3. Aguarde o Maven baixar as dependências (barra de progresso no canto inferior direito).
4. Com o MySQL ligado, abra `GestaoReceitasApplication` e clique no ▶ verde.
5. Acesse **http://localhost:8080**.

### Pelo terminal

```bash
# Windows
mvnw.cmd spring-boot:run

# Linux / macOS
./mvnw spring-boot:run
```

Para gerar o pacote executável: `mvnw.cmd clean package` e depois
`java -jar target/gestao-receitas-0.0.1-SNAPSHOT.jar`.

No console devem aparecer:

```
Carga inicial de categorias executada: 7 registro(s) inserido(s).      (só na primeira vez)
Carga inicial de ingredientes executada: 18 registro(s) inserido(s).   (só na primeira vez)
Started GestaoReceitasApplication in ... seconds
```

## Usuário inicial

Não existe senha fixa no código nem nas variáveis de ambiente. Tudo é feito pela interface:

1. **Primeiro acesso (administrador)** — num banco novo, a tela de login mostra o aviso
   *"Primeiro acesso: nenhum administrador foi configurado"* com o link **Configurar administrador**
   (`/primeiro-acesso`). Preencha nome, e-mail e senha: o administrador é criado com a senha em BCrypt.
   Assim que ele existe, a tela deixa de funcionar (redireciona para o login) e ninguém consegue criar
   outro administrador por esse caminho. **Faça o primeiro acesso logo depois de subir um banco novo**,
   principalmente na web: quem configurar primeiro se torna o administrador.
2. **Cadastro público** — em `/cadastro` qualquer pessoa cria uma conta com perfil **USUARIO**.
   Não é possível criar um administrador por esse caminho.

*Alternativa opcional:* definir `ADMIN_EMAIL` e `ADMIN_SENHA` nas variáveis de ambiente antes da
primeira inicialização também cria o administrador (as variáveis são ignoradas se já existir um).

| Perfil | Pode |
|---|---|
| USUARIO | Usar todo o sistema: receitas, ingredientes, categorias, dashboard e relatórios |
| ADMIN | Tudo do USUARIO + área administrativa (`/admin/usuarios`) |

## Testes automatizados

```bash
mvnw.cmd test          # Windows
./mvnw test            # Linux / macOS
```

No IntelliJ: botão direito em `src/test/java` → **Run 'All Tests'**.

Os testes usam um banco **H2 em memória** (perfil `test`), então **não precisam do MySQL** e não
alteram os seus dados.

| Classe de teste | O que verifica |
|---|---|
| `CalculoCustoServiceTest` | Conversões g/kg e ml/L, unidades incompatíveis, custo por ingrediente, custo total e por porção, margem (0 ≤ m < 100), preço sugerido e lucro, incluindo o exemplo do enunciado |
| `ReceitaServiceTest` | Cadastro com cálculo, validações (categoria, ingrediente inexistente, repetido, desativado, unidade incompatível), edição e recálculo quando o preço muda |
| `CategoriaServiceTest`, `IngredienteServiceTest`, `UsuarioServiceTest` | Regras de negócio: nomes únicos, exclusão bloqueada, troca de unidade, cadastro com BCrypt |
| `RelatorioServiceTest` | Médias, margem média, rankings e datas enviadas às consultas |
| `RelatorioIntegracaoTest` | Consultas agregadas com registros gravados e filtros por período (datas inclusivas) |
| `CargaInicialIntegracaoTest` | Carga inicial executada uma vez, sem duplicar |
| `SegurancaIntegracaoTest` | Login válido/inválido, usuário desativado, CSRF, logout, 401/403, área admin |
| `CategoriaApiIntegracaoTest`, `IngredienteApiIntegracaoTest`, `ReceitaApiIntegracaoTest` | Endpoints REST com persistência: códigos 200/201/204/400/401/403/404/409 |
| `PaginasWebIntegracaoTest` | Renderização de todas as páginas, formulários, mensagens de validação e exclusões |

## Arquitetura em camadas

```
br.com.gestaoreceitas
├── model        Entidades JPA e enums
├── repository   Acesso a dados (Spring Data JPA)
├── service      Regras de negócio e cálculos
├── controller   Páginas web (Thymeleaf) e API REST
├── dto          Objetos de entrada e saída
├── config       Configurações e carga inicial
├── security     Autenticação e autorização
└── exception    Exceções e tratamento centralizado de erros
```

| Camada | Responsabilidade | Principais classes |
|---|---|---|
| **model** | Representa as tabelas e os relacionamentos. Define chaves, restrições de unicidade, tipos `DECIMAL` e datas. Não contém regras de negócio. | `Usuario`, `Categoria`, `Ingrediente`, `Receita`, `ReceitaIngrediente`, `UnidadeMedida`, `Perfil` |
| **repository** | Interfaces do Spring Data JPA. Fazem as consultas, inclusive as agregadas (COUNT, SUM, GROUP BY) dos relatórios. | `ReceitaRepository`, `IngredienteRepository`, ... |
| **service** | Regras de negócio e cálculos, com transações (`@Transactional`). É a única camada que decide o que pode ou não ser feito. | `CalculoCustoService`, `ReceitaService`, `IngredienteService`, `CategoriaService`, `RelatorioService`, `UsuarioService` |
| **controller** | Recebe as requisições, valida a entrada (`@Valid`), chama o service e devolve uma página ou JSON. Não tem regra de negócio nem acessa o banco diretamente. | `ReceitaWebController`, `ReceitaApiController`, `DashboardController`, ... |
| **dto** | Contratos de entrada (formulários e JSON, com Bean Validation) e de saída (respostas sem dados internos, como a senha). Evitam expor entidades JPA e recursão no JSON. | `ReceitaRequest`, `ReceitaResponse`, `ReceitaForm`, `RelatorioResponse`, `TotaisReceitas`, ... |
| **config** | Configurações gerais: carga inicial idempotente, criação do primeiro administrador e formatação de valores em pt-BR. | `CargaInicialConfig`, `AdminInicialConfig`, `Formatador` |
| **security** | Spring Security: login por formulário, sessão, BCrypt, regras de acesso e respostas 401/403 em JSON para a API. | `SecurityConfig`, `UsuarioDetailsService`, `UsuarioAutenticado` |
| **exception** | Exceções de negócio e o tratamento centralizado que as converte em respostas HTTP padronizadas. | `ApiExceptionHandler`, `RegraNegocioException`, `ConflitoException`, ... |

**Fluxo de uma requisição** (exemplo: salvar uma receita):

```
Navegador ──POST /receitas──▶ ReceitaWebController ──▶ ReceitaService ──▶ CalculoCustoService
                               (valida o formulário)    (regras + transação)   (custos e preço)
                                                              │
                                                              ▼
                                                     ReceitaRepository ──▶ MySQL
```

Injeção de dependência por construtor em todas as classes.

## Modelo de dados

```mermaid
erDiagram
    CATEGORIAS ||--o{ RECEITAS : "classifica"
    RECEITAS ||--|{ RECEITA_INGREDIENTES : "possui"
    INGREDIENTES ||--o{ RECEITA_INGREDIENTES : "é usado em"

    USUARIOS {
        bigint id PK
        varchar nome
        varchar email UK
        varchar senha_hash "BCrypt"
        varchar perfil "USUARIO ou ADMIN"
        boolean ativo
    }
    CATEGORIAS {
        bigint id PK
        varchar nome UK
        varchar descricao
    }
    INGREDIENTES {
        bigint id PK
        varchar nome UK
        varchar unidade_medida "G, KG, ML, L, UN"
        decimal preco_compra "12,2"
        decimal quantidade_compra "12,3"
        decimal estoque_atual "12,3"
        boolean pre_cadastrado
        boolean ativo "desativação lógica"
    }
    RECEITAS {
        bigint id PK
        varchar nome
        bigint categoria_id FK
        int porcoes
        decimal margem_lucro "5,2"
        decimal custo_total "15,4"
        decimal custo_por_porcao "15,4"
        decimal preco_venda_sugerido "15,4"
        decimal lucro_estimado "15,4"
        datetime data_criacao
    }
    RECEITA_INGREDIENTES {
        bigint id PK
        bigint receita_id FK
        bigint ingrediente_id FK
        decimal quantidade "12,3"
        varchar unidade_medida
        decimal custo "15,4"
    }
```

- Uma receita pertence a **uma categoria** e tem **vários ingredientes**; um ingrediente pode estar em
  **várias receitas**. A tabela `receita_ingredientes` guarda a quantidade e a unidade usadas.
- Restrições: nomes únicos em categorias e ingredientes, e-mail único em usuários, e um ingrediente
  no máximo uma vez por receita (`uk_receita_ingrediente`).
- **Integridade**:
  - categoria com receitas não pode ser excluída (HTTP 409);
  - ingrediente usado em receitas não pode ser excluído — deve ser **desativado**;
  - ingrediente usado só pode trocar de unidade dentro da mesma grandeza (kg ↔ g, L ↔ ml);
  - excluir uma receita remove também os seus itens.

## Regras de cálculo

Todos os cálculos ficam no `CalculoCustoService`, usam `BigDecimal` e guardam 4 casas decimais;
o arredondamento para 2 casas acontece só na apresentação.

| Valor | Fórmula |
|---|---|
| Custo do ingrediente | preço de compra × quantidade usada (convertida para a unidade de compra) ÷ quantidade de compra |
| Custo total | soma dos custos dos ingredientes |
| Custo por porção | custo total ÷ porções |
| Preço de venda sugerido | custo total ÷ (1 − margem ÷ 100) |
| Lucro estimado | preço sugerido − custo total |

- A **margem é o percentual de lucro sobre o preço de venda** (não um acréscimo sobre o custo) e deve
  ser **≥ 0% e < 100%**.
- Conversões só entre unidades compatíveis (g ↔ kg, ml ↔ L). Ingredientes em unidades (ex.: ovos)
  não são convertidos para peso ou volume.
- **Medidas caseiras** são conversões cadastradas explicitamente por ingrediente
  (ex.: 1 xícara (chá) de farinha = 120 g). Uma receita que usa 2 xícaras é calculada como 240 g.
  A equivalência precisa estar numa unidade da mesma grandeza da unidade de compra. Medidas usadas em
  receitas não podem ser excluídas, e um ingrediente com medidas não pode mudar de grandeza.
- **Histórico de preços**: cada cadastro ou mudança de preço, quantidade ou unidade de compra gera um
  registro, comparado pelo preço de referência (R$/kg, R$/L ou R$/un).
- **Estoque e produção**: o estoque fica na unidade de compra. Entradas em outra unidade compatível são
  convertidas (500 g → 0,5 kg). Uma produção é a receita inteira feita N vezes (lotes, sem ajuste de
  porções): para cada ingrediente, quantidade usada × lotes, convertida para a unidade de compra, sai do
  estoque. A produção só é registrada se houver estoque de todos os ingredientes, e guarda o custo do dia.
  Alterar o estoque no cadastro do ingrediente gera um ajuste. Receitas com produções não podem ser excluídas.
- Ao alterar o preço, a quantidade ou a unidade de um ingrediente, **todas as receitas que o usam são
  recalculadas**.
- A quantidade de porções é fixa: não há ajuste de porções.

**Exemplos**

- 1 kg de farinha custa R$ 8,00 e a receita usa 250 g → custo da farinha = **R$ 2,00**.
- Custo total R$ 100,00 com margem de 30% → preço sugerido **R$ 142,86** e lucro **R$ 42,86**.

**Relatórios**: os valores dos relatórios são estimativas para uma produção de cada receita — **não são
faturamento**. O filtro por período usa a **data de criação** das receitas, incluindo a data inicial e a
data final.

**Vendas (faturamento real)**: cada venda registra a receita, a data (não pode ser futura), as porções
vendidas e o preço cobrado por porção (vazio = preço sugerido ÷ porções). O custo por porção da receita é
guardado no dia da venda.

| Valor | Fórmula |
|---|---|
| Valor da venda | preço por porção × porções vendidas |
| Custo da venda | custo por porção (no dia da venda) × porções vendidas |
| Lucro real | valor − custo |
| Margem real do período | lucro ÷ faturamento × 100 |

A página `/vendas` mostra o mês atual por padrão (filtro pela data da venda, datas incluídas). Receitas
com vendas não podem ser excluídas.

## Páginas e endpoints

### Páginas (Thymeleaf)

| Endereço | Página |
|---|---|
| `/login`, `/cadastro` | Login e cadastro público (únicas páginas sem login) |
| `/` | Dashboard |
| `/receitas`, `/receitas/nova`, `/receitas/{id}`, `/receitas/{id}/editar` | Receitas |
| `/ingredientes`, `/ingredientes/novo`, `/ingredientes/{id}/editar` | Ingredientes |
| `/ingredientes/{id}` | Histórico de preços (tabela e gráfico), medidas caseiras, estoque e entradas do ingrediente |
| `/estoque` | Situação do estoque de todos os ingredientes e últimas movimentações |
| `/producoes`, `/producoes/nova` | Produções registradas e registro de produção (com verificação do estoque) |
| `/vendas?inicio=&fim=`, `/vendas/nova` | Faturamento real, lucro, gráfico por dia, receitas mais vendidas e registro de venda |
| `/categorias`, `/categorias/nova`, `/categorias/{id}/editar` | Categorias |
| `/relatorios?inicio=AAAA-MM-DD&fim=AAAA-MM-DD` | Relatórios |
| `/admin/usuarios` | Usuários (somente ADMIN) |

### API REST

Todos os endpoints (exceto os marcados como públicos) exigem login. A API usa a **mesma sessão** do
login web: faça login em `/login` e use o cookie `JSESSIONID`. Requisições POST, PUT, PATCH e DELETE
exigem o **token CSRF** no cabeçalho `X-CSRF-TOKEN` (obtido em `GET /api/auth/csrf`).

| Método | Endpoint | Descrição | Respostas |
|---|---|---|---|
| GET | `/api/auth/csrf` | Token CSRF *(público)* | 200 |
| POST | `/api/auth/cadastro` | Cadastro de usuário comum *(público)* | 201, 400, 409 |
| GET | `/api/auth/me` | Usuário logado | 200, 401 |
| GET | `/api/categorias?nome=` | Lista/busca categorias | 200 |
| GET | `/api/categorias/{id}` | Detalhe | 200, 404 |
| POST | `/api/categorias` | Cria | 201, 400, 409 |
| PUT | `/api/categorias/{id}` | Atualiza | 200, 400, 404, 409 |
| DELETE | `/api/categorias/{id}` | Exclui (bloqueado se houver receitas) | 204, 404, 409 |
| GET | `/api/ingredientes?nome=&incluirInativos=` | Lista/busca ingredientes | 200 |
| GET | `/api/ingredientes/unidades` | Unidades aceitas | 200 |
| GET | `/api/ingredientes/{id}` | Detalhe | 200, 404 |
| POST | `/api/ingredientes` | Cria | 201, 400, 409 |
| PUT | `/api/ingredientes/{id}` | Atualiza e recalcula as receitas | 200, 400, 404, 409 |
| PATCH | `/api/ingredientes/{id}/desativar` · `/reativar` | Desativação lógica | 200, 404 |
| DELETE | `/api/ingredientes/{id}` | Exclui (bloqueado se usado) | 204, 404, 409 |
| GET | `/api/ingredientes/{id}/historico` | Histórico de preços, com preço de referência e variação | 200, 404 |
| GET | `/api/ingredientes/{id}/medidas` | Medidas caseiras do ingrediente | 200, 404 |
| POST | `/api/ingredientes/{id}/medidas` | Cria medida (`nome`, `quantidade`, `unidadeMedida`) | 201, 400, 404, 409 |
| DELETE | `/api/ingredientes/{id}/medidas/{medidaId}` | Exclui medida (bloqueado se usada) | 204, 404, 409 |
| POST | `/api/estoque/{ingredienteId}/entradas` | Entrada no estoque (`quantidade`, `unidadeMedida`, `observacao`) | 201, 400, 404 |
| GET | `/api/estoque/movimentacoes?ingredienteId=` | Últimas movimentações | 200, 404 |
| GET | `/api/estoque/alertas` | Ingredientes com estoque igual ou abaixo do mínimo | 200 |
| GET | `/api/producoes` | Produções registradas | 200 |
| GET | `/api/producoes/necessidades?receitaId=&lotes=` | Consumo previsto e estoque disponível | 200, 400, 404 |
| POST | `/api/producoes` | Registra produção e baixa o estoque (`receitaId`, `lotes`, `dataProducao`, `observacao`) | 201, 400, 404 |
| GET | `/api/vendas?inicio=&fim=` | Vendas do período | 200, 400 |
| GET | `/api/vendas/resumo?inicio=&fim=` | Faturamento, custo, lucro, margem real, totais por dia e por receita | 200, 400 |
| POST | `/api/vendas` | Registra venda (`receitaId`, `dataVenda`, `quantidadePorcoes`, `precoUnitario`, `observacao`) | 201, 400, 404 |
| DELETE | `/api/vendas/{id}` | Exclui venda | 204, 404 |
| GET | `/api/receitas?nome=&categoriaId=` | Lista/busca receitas | 200 |
| GET | `/api/receitas/{id}` | Detalhe com ingredientes e custos | 200, 404 |
| POST | `/api/receitas` | Cria e calcula | 201, 400 |
| PUT | `/api/receitas/{id}` | Atualiza e recalcula | 200, 400, 404 |
| DELETE | `/api/receitas/{id}` | Exclui | 204, 404 |
| POST | `/api/receitas/simular` | Calcula sem salvar | 200, 400 |
| GET | `/api/relatorios?inicio=&fim=` | Relatório do período | 200, 400 |
| GET | `/api/relatorios/dashboard` | Indicadores do dashboard | 200 |

Sem login, a API responde **401** em JSON; sem permissão ou sem CSRF, **403**. Erros seguem o formato:

```json
{
  "status": 400,
  "erro": "Dados inválidos",
  "mensagem": "Verifique os campos informados.",
  "campos": { "margemLucro": "A margem de lucro deve ser menor que 100%." },
  "timestamp": "2026-10-13T10:00:00"
}
```

**Exemplo de criação de receita:**

```json
POST /api/receitas
{
  "nome": "Bolo simples",
  "categoriaId": 5,
  "porcoes": 12,
  "margemLucro": 40,
  "modoPreparo": "Misture tudo e asse por 40 minutos.",
  "ingredientes": [
    { "ingredienteId": 1, "quantidade": 500, "unidadeMedida": "G" },
    { "ingredienteId": 4, "quantidade": 3, "unidadeMedida": "UN" }
  ]
}
```

**Testando a API pelo navegador:** logado no sistema, abra o console (F12) em qualquer página interna:

```js
const h = { 'Content-Type': 'application/json',
  [document.querySelector('meta[name=_csrf_header]').content]: document.querySelector('meta[name=_csrf]').content };
fetch('/api/categorias', { method: 'POST', headers: h, body: JSON.stringify({ nome: 'Lanches' }) })
  .then(r => r.json().then(b => console.log(r.status, b)));
```

## Segurança

- Senhas com **BCrypt**; nenhuma senha em texto puro, no código ou no log.
- **Login por formulário com sessão HTTP**; o ID da sessão é trocado no login (proteção contra
  fixação de sessão) e o cookie é `HttpOnly` e `SameSite=Lax`.
- **CSRF habilitado** em toda a aplicação, inclusive na API.
- Todas as páginas e endpoints exigem login, exceto login, cadastro, arquivos estáticos e as rotas
  públicas de autenticação.
- Cadastro público só cria **USUARIO**; o primeiro **ADMIN** vem das variáveis de ambiente.
- "E-mail inexistente" e "senha errada" mostram a mesma mensagem, para não revelar contas cadastradas.
- A API nunca devolve entidades JPA nem a senha: sempre DTOs.

## Publicação na web (Render + TiDB Cloud)

Para apresentar o sistema pela internet sem custo:

| Parte | Serviço gratuito | Observação |
|---|---|---|
| Aplicação | **Render** (Web Service, plano Free, via `Dockerfile`) | "Dorme" após 15 minutos sem acesso; o primeiro acesso depois disso leva até ~1 minuto |
| Banco de dados | **TiDB Cloud Starter** (compatível com MySQL) | Exige conexão com SSL; porta 4000 |

O desenvolvimento local com XAMPP continua igual: os valores da web são informados apenas por
variáveis de ambiente no Render.

### 1. Banco no TiDB Cloud

1. Crie um cluster **Starter**, compatibilidade **MySQL**, região **AWS N. Virginia (us-east-1)**.
2. Em **Connect**, gere a senha e anote host, porta (4000) e usuário (com prefixo, ex.: `xxxx.root`).
3. No **SQL Editor**: `CREATE DATABASE gestao_receitas;` (as tabelas são criadas pela aplicação).

No lugar do phpMyAdmin, use o SQL Editor do TiDB Cloud, o MySQL Workbench ou a aba *Database* do IntelliJ.

### 2. Aplicação no Render

1. Em render.com, entre com o GitHub e clique em **New → Web Service**.
2. Escolha o repositório `gestao-receitas`. **Language/Runtime: Docker**, **Region: Virginia**,
   **Instance Type: Free**.
3. Em **Environment Variables**:

| Variável | Valor |
|---|---|
| `DB_URL` | `jdbc:mysql://HOST:4000/gestao_receitas?sslMode=VERIFY_IDENTITY&serverTimezone=America/Sao_Paulo` |
| `DB_USERNAME` | usuário do TiDB (ex.: `xxxx.root`) |
| `DB_PASSWORD` | senha do TiDB |
| `SESSION_COOKIE_SECURE` | `true` |

4. Clique em **Create Web Service** e acompanhe o log até aparecer `Started GestaoReceitasApplication`.
5. Abra o endereço `https://<nome>.onrender.com`, faça o **primeiro acesso** e crie o administrador.

O `Dockerfile` compila o projeto com Maven e Java 21 e roda o JAR limitando a memória da JVM
(o plano gratuito tem 512 MB). A porta é lida da variável `PORT`, informada pelo Render, e
`server.forward-headers-strategy=framework` mantém os redirecionamentos em HTTPS.

### Antes de apresentar

- Abra o site alguns minutos antes, para "acordar" o serviço.
- Cada novo envio para a branch `main` do GitHub gera uma nova publicação automática no Render.

## Roteiro de demonstração

Tempo estimado: 10 a 15 minutos.

1. **Início** — mostre o console: carga inicial e `Started GestaoReceitasApplication`.
   No phpMyAdmin, mostre as tabelas e os 18 ingredientes iniciais.
2. **Segurança** — acesse `http://localhost:8080/receitas` sem login → redireciona para o login.
   Tente uma senha errada → mensagem de erro.
3. **Cadastro** — crie uma conta em *Cadastre-se*. No phpMyAdmin, mostre que `senha_hash` começa com
   `$2a$` e o perfil é `USUARIO`.
4. **Ingredientes** — mostre a lista, a busca e o cadastro de um ingrediente
   (ex.: *Cacau em pó*, 200 g por R$ 12,00). Tente um preço negativo → mensagem de validação.
5. **Receita** — em *Receitas → Nova receita*, cadastre um bolo com farinha (500 g), ovos (3 un),
   leite (240 ml) e açúcar (300 g), 12 porções e margem de 40%. Mostre o **resumo financeiro sendo
   atualizado enquanto digita** e que ovos não aceitam gramas.
6. **Cálculo** — no detalhe da receita, explique custo por ingrediente, custo total, custo por porção,
   preço sugerido e lucro (fórmula na tela). Edite a margem para 50% e mostre o novo preço.
7. **Recálculo automático** — altere o preço da farinha e volte à receita: o custo mudou.
8. **Integridade** — tente excluir a farinha (usada) → aviso para desativar. Tente excluir a categoria
   da receita → bloqueado.
9. **Dashboard e relatórios** — mostre os indicadores, os gráficos, o filtro *Este mês* e a explicação
   de que os valores não são faturamento.
10. **API REST** — mostre `GET /api/receitas` no navegador e um `POST` pelo console (seção acima),
    incluindo um erro 409 (categoria duplicada).
11. **Administração** — entre com o administrador e mostre *Usuários*; com o usuário comum,
    `/admin/usuarios` responde *Acesso negado*.
12. **Testes** — rode `mvnw.cmd test` e mostre todos passando.

## Solução de problemas

| Problema | Solução |
|---|---|
| `Communications link failure` ou `Unable to open JDBC Connection` | O MySQL não está ligado ou a porta não é 3306. Ligue-o no XAMPP. |
| `Access denied for user 'root'@'localhost'` | Informe `DB_PASSWORD` (ou `DB_USERNAME`) nas variáveis de ambiente. |
| O IntelliJ diz que o arquivo não é executável | Botão direito no `pom.xml` → *Add as Maven Project* e selecione o JDK 21. |
| `release version 21 not supported` | O projeto está usando um JDK antigo: selecione o JDK 21 em *Project Structure*. |
| Página sem estilo ou sem gráficos | Os arquivos de Bootstrap e Chart.js vêm da internet (CDN). Verifique a conexão. |
| Nenhum administrador criado | Use o link **Configurar administrador** na tela de login (aparece enquanto não existir um ADMIN). |
| Na web, a página demora para abrir | O serviço gratuito do Render "dorme" sem acesso; aguarde até ~1 minuto no primeiro acesso. |
| Na web, erro de conexão com o banco | Confira `DB_URL` (host, porta 4000 e `sslMode=VERIFY_IDENTITY`), `DB_USERNAME` com o prefixo e `DB_PASSWORD`. |
| Porta 8080 ocupada | Defina `PORT=8081` nas variáveis de ambiente. |
