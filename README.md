# Coleta Seletiva - Backend

API acadêmica de Programação Web I para conectar moradores, pontos de coleta e operadores de recolhimento de recicláveis.

## Versões e reprodução com Docker

| Componente | Versão do projeto |
| --- | --- |
| Java | 21 |
| Spring Boot | 4.1.2 |
| Maven Wrapper | Maven 3.10.0 |
| PostgreSQL | 17 (imagem `postgres:17`) |
| SpringDoc OpenAPI | 3.2.0 |

Para reproduzir no Linux, macOS ou WSL, instale o JDK 21, Git e Docker com o
plugin Compose. Os roteiros de validação usam Python 3. A partir da raiz
do repositório, execute:

```bash
cd coleta-seletiva-api
test -f .env || cp .env.example .env
```

Em uma instalação nova, defina a senha do PostgreSQL e `DEMO_PASSWORD` no `.env` antes de subir a API. A senha de demonstração precisa ter ao menos 8 caracteres.
As credenciais devem coincidir com as do banco se o volume já estiver inicializado.

```bash
docker compose up -d --wait db
set -a
. ./.env
set +a
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

O Compose disponibiliza o banco na porta local 5433. O Flyway aplica as
migrações de `src/main/resources/db/migration` ao iniciar e o Hibernate valida o
esquema. A API fica disponível na porta 8080. Com o perfil `demo` e `DEMO_PASSWORD`
configurada, faça login no Swagger ou no Postman com um dos e-mails abaixo e a
senha definida localmente.

| E-mail | Perfil |
| --- | --- |
| `admin@demo.exemplo.org` | ADMINISTRADOR |
| `maria@demo.exemplo.org` | MORADOR |
| `ana@demo.exemplo.org` | OPERADOR do ponto A |
| `bruno@demo.exemplo.org` | OPERADOR do ponto B |

`POST /api/v1/auth/login` recebe `{"email":"...","senha":"..."}` e devolve
`token`, `tipo`, `expiraEm` e `contexto`. Copie o token para **Authorize**
no Swagger ou **Authorization → Bearer Token** no Postman. As chamadas
restritas usam `Authorization: Bearer <token>`. A consulta pública continua
acessível por `/api/v1/publico/**`.

Para criar uma conta própria de morador, use `POST /api/v1/auth/cadastro`
com `nome`, `email`, `senha` e `telefone` opcional. O administrador pode
vincular contas a cadastros existentes com `POST /api/v1/usuarios`.
As permissões vêm da tabela `role`, vinculada a `usuario`, e são
consultadas novamente a cada requisição autenticada.

Para testar um reinício, encerre a aplicação com `Ctrl+C` e repita o comando
do Maven mantendo o mesmo banco. Configure `JWT_SECRET` com pelo menos 32
bytes para reutilizar tokens entre reinícios. Sem essa variável, a API gera
uma chave temporária e será necessário fazer login novamente.
Para parar o banco ao terminar, execute `docker compose down` na pasta da API.


## Pré-requisitos

- **JDK 21** instalado e configurado no ambiente.
- **Git** instalado para clonar o repositório e contribuir com o projeto.
- **PostgreSQL** instalado e em execução, com:
  - banco de dados criado para a aplicação;
  - usuário e senha de acesso;
  - permissões para criar e alterar tabelas, necessárias às migrações do Flyway.
- **Acesso à internet na primeira execução**, para baixar o Maven e as dependências.
- **IDE ou editor com suporte a Java**, de sua preferência.

O projeto inclui o **Maven Wrapper**, configurado para utilizar o Maven
3.10.0. A instalação global do Maven é opcional.

Utilize `./mvnw` no Linux/macOS ou `.\mvnw.cmd` no Windows.
As dependências declaradas no `pom.xml` são baixadas automaticamente pelo Maven.

## Variáveis de ambiente

Antes de executar a aplicação, crie um banco no PostgreSQL e configure as
variáveis abaixo. O usuário precisa de permissões para criar e alterar
tabelas, utilizadas pelas migrações do Flyway.

| Variável | Descrição |
| --- | --- |
| `SPRING_DATASOURCE_URL` | URL de conexão JDBC com o PostgreSQL |
| `SPRING_DATASOURCE_USERNAME` | Usuário do banco |
| `SPRING_DATASOURCE_PASSWORD` | Senha do usuário |
| `JWT_SECRET` | Chave de assinatura com pelo menos 32 bytes UTF-8. Vazia gera chave temporária |
| `APP_CORS_ALLOWED_ORIGINS` | Origens permitidas para acesso à API pelo navegador, separadas por vírgula. O padrão é `http://localhost:8081,http://127.0.0.1:8081` |
| `APP_ADMIN_EMAIL` | E-mail da primeira conta administrativa, configurado junto com sua senha |
| `APP_ADMIN_PASSWORD` | Senha inicial do administrador. Contas existentes mantêm sua senha |
| `DEMO_PASSWORD` | Senha dos atores fictícios, usada somente no perfil demo |

Se o Expo Web rodar em outro endereço, configure `APP_CORS_ALLOWED_ORIGINS` com
o esquema, o host e a porta de cada origem, sem caminhos ou curingas. O navegador
envia o token no cabeçalho `Authorization: Bearer <token>`.

Exemplo no Linux/macOS:

```bash
export SPRING_DATASOURCE_URL='jdbc:postgresql://localhost:5432/coleta_seletiva'
export SPRING_DATASOURCE_USERNAME='seu_usuario'
export SPRING_DATASOURCE_PASSWORD='sua_senha_local'
```

No Windows, utilizando PowerShell:

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5432/coleta_seletiva'
$env:SPRING_DATASOURCE_USERNAME = 'seu_usuario'
$env:SPRING_DATASOURCE_PASSWORD = 'sua_senha_local'
```

Substitua os valores pelos dados do seu ambiente. As variáveis também
podem ser configuradas na IDE. Não versione credenciais reais.

## Execução e testes

Execute os comandos do Maven Wrapper na pasta `coleta-seletiva-api`, onde está o
`pom.xml`, usando o terminal em que configurou as variáveis.

### Conferir o ambiente

```bash
./mvnw --version
```

A saída deve indicar Java 21 e a versão do Maven utilizada pelo projeto.

### Executar os testes

Com JDK 21, Python 3 e Docker em execução, rode a partir da raiz do repositório
no Linux, macOS ou WSL.

```bash
python3 coleta-seletiva-api/scripts/validar_api.py
```

O roteiro cria um PostgreSQL 17 descartável com credenciais temporárias e porta
local escolhida pelo Docker. O Maven executa a suíte e grava os relatórios em
`coleta-seletiva-api/target/surefire-reports`. O container é encerrado ao final.

Para usar seu próprio PostgreSQL, configure as variáveis para um banco reservado
aos testes e rode o Maven Wrapper na pasta da API.

```bash
./mvnw test
```

### Executar os oito cenários de aceite

Com a API-13 e a API-16 integradas ao checkout, rode a partir da raiz.

```bash
python3 coleta-seletiva-api/scripts/validar_api.py --aceite
```

O roteiro roda a suíte, gera o JAR e percorre os oito cenários via HTTP. No
último cenário ele inicia outro processo da aplicação com o mesmo banco
descartável e confere os registros e indicadores. A saída informa o resultado
de cada cenário. O roteiro e a evidência da execução estão em
[Aceite da API-17](docs/evidencias/api-17-aceite.md).

Neste notebook, execute o roteiro pelo limitador de recursos descrito
em [Como contribuir](CONTRIBUTING.md#validações-neste-notebook).

### Iniciar a aplicação

```bash
./mvnw spring-boot:run
```

Aguarde a confirmação de inicialização no terminal. Para encerrar,
pressione `Ctrl+C`.

No Windows, substitua `./mvnw` por `.\mvnw.cmd`, mantendo os argumentos.

### Perfil local de demonstração (atores fictícios)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

Com o perfil `demo`, a API cria cadastros fictícios e, quando
`DEMO_PASSWORD` está preenchida, suas contas de acesso.
`GET /api/v1/demo/atores` exige token de administrador e lista os atores e
seus vínculos. Para trocar de perfil, faça login com outra conta.
A migração V9 acrescenta contas e roles sem alterar os cadastros existentes.
O administrador cria as contas vinculadas aos moradores e operadores anteriores.

## Paginação e transações

As listagens retornam `Page<DTO>` do Spring diretamente no controller.
Os parâmetros são `page=0`, `size=20` e `sort` nos campos permitidos
por cada endpoint. A resposta usa `number` para o número da página.
Os defaults ficam em `@PageableDefault`/`@SortDefault` nos controllers e
a ordenação e o recorte da página são executados no PostgreSQL.
`size` aceita de 1 a 100 e valores inválidos retornam 400.

As transações de escrita agrupam validações, alterações, locks e histórico.
Consultas escalares usam diretamente os repositories. Leituras que convertem
relacionamentos JPA usam `@Transactional(readOnly = true)` para carregar
os dados dentro do serviço, com `spring.jpa.open-in-view=false`.


## Verificação antes do PR

- [ ] Maven Wrapper executado com Java 21.
- [ ] Testes concluídos com sucesso.
- [ ] Aplicação iniciada e conectada ao PostgreSQL.

## Documentação e evidências da primeira unidade

- [OpenAPI versionado](docs/openapi.yaml) com esquemas atualizados e exemplos de requisição.
  Com o servidor rodando, consulte o Swagger UI em
  [localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) e a
  especificação gerada pelo SpringDoc em
  [localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).
- [Relatório da primeira unidade](docs/evidencias/api-18-entrega.md) com DER,
  decisões, roteiro de aceite, persistência e desempenho.
- [Validação da autenticação e paginação](docs/evidencias/refatoracao-autenticacao-paginacao.md)
  com o novo contrato, os testes e as medições após a refatoração.

Com as APIs 13, 16 e 17 integradas, execute da raiz para gerar e medir a carga
de 1.000 solicitações fictícias em um PostgreSQL descartável:

```bash
python3 -B coleta-seletiva-api/scripts/desempenho_api.py
```

O roteiro inicia a aplicação duas vezes no mesmo banco, confere dados e
indicadores e mede o p95 de cinco consultas HTTP. Se já executou o aceite da
API-17 no mesmo checkout e o JAR está atualizado, acrescente
`--usar-jar-existente`. Neste notebook, rode o comando com o limitador indicado
em [Como contribuir](CONTRIBUTING.md#validações-neste-notebook).
