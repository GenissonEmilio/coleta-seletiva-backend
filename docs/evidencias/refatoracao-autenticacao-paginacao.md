# Autenticação, paginação e transações

Validação local em 12/12/2026, com OpenJDK 25.0.5 compilando para Java 21,
PostgreSQL 17.11 descartável e o mesmo esquema Flyway usado pela aplicação.
O workflow da PR executa os testes com Java 21.

## Mudanças de contrato

- `POST /api/v1/auth/login` autentica por e-mail e senha e emite um JWT de uma hora.
- `POST /api/v1/auth/cadastro` cria somente contas de morador. A criação de contas
  administrativas ou vinculadas a operadores exige administrador em `POST /api/v1/usuarios`.
- As tabelas `usuario` e `role` são criadas pela migração aditiva V9, sem alterar
  os cadastros existentes nem atribuir senhas a eles. As senhas são hashes BCrypt.
- As rotas restritas recebem `Authorization: Bearer <token>`. Cabeçalhos antigos
  de seleção de ator não autenticam. Indicadores exigem `ADMINISTRADOR`.
- A role, a situação da conta e os vínculos ativos são consultados no banco a cada
  requisição; mudar a role afeta inclusive tokens já emitidos.
- Listagens retornam `Page` do Spring. O índice da página na resposta é `number`;
  a entrada continua `page=0&size=20`. O limite é 100 e entradas inválidas retornam 400.
- Defaults ficam nos controllers, com ordenação e paginação aplicadas na consulta
  ao banco. Os services convertem entidades com `Page.map`.
- As classes próprias de paginação foram removidas. `open-in-view=false` impede
  que a serialização dependa de uma sessão JPA aberta. Escritas mantêm transações;
  leituras que carregam relacionamentos durante a conversão mantêm `readOnly=true`.

## Verificações

O roteiro `validar_api.py --aceite` passou com **215 testes, nenhuma falha ou erro,
nenhum teste ignorado**, e **8 de 8 cenários HTTP** aprovados. Inclui persistência
de solicitações, itens e histórico após reiniciar a aplicação no mesmo banco.

Os testes de autenticação cobrem login, BCrypt, normalização de e-mail, cadastro
atômico, duplicidade, tokens adulterados e expirados, contas/vínculos inativos,
role alterada no banco, proibição de autopromoção e acesso aos próprios cadastros.
As rotas de indicadores foram verificadas com 401 sem login, 403 para morador e
200 para administrador. A suíte preserva as verificações de concorrência e rollback.

O roteiro `desempenho_api.py --usar-jar-existente` conferiu **1.000 solicitações,
2.000 itens e 2.331 eventos**, incluindo releitura após reinício. Cada consulta
recebeu cinco aquecimentos e 30 medições sequenciais via HTTP, com autenticação
nas rotas restritas.

| Consulta | p95 (ms) | Máxima (ms) |
| --- | ---: | ---: |
| Pontos por município e material | 14,95 | 17,05 |
| Solicitações por período, situação e ponto | 21,85 | 27,97 |
| Detalhe com itens e histórico | 20,72 | 22,18 |
| Indicador de situações por período | 12,39 | 13,90 |
| Recolhimentos por período | 14,32 | 17,39 |
| Total das 150 medições | 18,15 | 27,97 |

Todas ficaram abaixo da meta de p95 de dois segundos. São medições locais de
requisições sequenciais, sem simular carga concorrente de produção.

## Reprodução

Da raiz, com Docker e Java configurados:

```bash
python3 -B coleta-seletiva-api/scripts/validar_api.py --aceite
python3 -B coleta-seletiva-api/scripts/desempenho_api.py --usar-jar-existente
```

Neste notebook, use o limitador de memória descrito em
[CONTRIBUTING.md](../../CONTRIBUTING.md#validações-neste-notebook).
Os roteiros criam credenciais temporárias, limitam o container PostgreSQL a
512 MiB/uma CPU e encerram seus próprios processos e containers ao terminar.
O `.env` de desenvolvimento e seus dados não são usados.

Para uso normal, configure `APP_ADMIN_EMAIL` e `APP_ADMIN_PASSWORD` juntos para
criar o primeiro administrador; ou `DEMO_PASSWORD` com o perfil `demo`. Contas
existentes mantêm suas senhas. `JWT_SECRET` com ao menos 32 bytes UTF-8 mantém
tokens entre reinícios; sem ela a chave é temporária e exige novo login.

O contrato completo e as permissões por rota estão em
[CONTRATO_API.md](../CONTRATO_API.md) e [openapi.yaml](../openapi.yaml).
