# Plano de execução de feedback — API

Data do evento: `2026-09-09`  
Escopo deste arquivo: plano de execução e evidência de API; não implementa código.  
Arquivo companheiro: [plano de apps](2026-09-09-feedback-apps-execution-plan.md).

## 1. Como usar este plano

Este documento transforma os lotes de feedback F01–F13 em trabalho rastreável para
um agente com pouca inferência. Cada tarefa possui dono, dependências, caminhos,
símbolos, passos ordenados, provas necessárias e um critério `Done` verificável.

O plano não autoriza deploy, assinatura, uso de dados reais, alteração de
credenciais, envio de mensagens ou exclusão destrutiva. A execução deve modificar
somente o backend e os artefatos de contrato que o worker receber explicitamente.

A implementação de produto segue a autoridade abaixo:

1. `app-ios/Bookclub/` para comportamento visível e decisões de fluxo;
2. `app-ios/BookclubTests/` para comportamento já protegido;
3. `contracts/bookclub-api-v1.openapi.json` para transporte pinado;
4. `design-system/design-tokens.json` para tokens visuais;
5. `docs/product/` e `fixtures/product/` para paridade;
6. Android reproduz o resultado com primitivos nativos.

Para transporte, este plano também lê o backend irmão apenas como fonte de
investigação: `../bookclub-api/`. A cópia local do backend não prova qual build
está instalado em staging ou produção.

## 2. Estado de proveniência e classificação

O snapshot consumido pelos apps foi inspecionado com estes dados:

| Item | Valor observado | Uso no plano |
| --- | --- | --- |
| Backend source revision | `1bfc4be5435ee9ffc248fdccaa9eb94452805060` | Ref exata a sincronizar, se o contrato mudar |
| Snapshot SHA-256 | `dd31099f88f754c8e6d1864d66f090f8c8779653fd4aaffc91748f0e984fc875` | Guarda de integridade antes/depois |
| Snapshot source | `contracts/bookclub-api-v1.openapi.json` | Fonte de transporte atual |
| Refresh record | `contracts/README.md` | Registro de deploy ausente |
| Context pin antigo | `6b2581332435a197453d509623d9636bad0f7c19` | Contexto stale; não usar como contrato atual |
| Deploy/build instalado | Não confirmado | Toda conclusão de incidente live fica `inconclusive` sem prova |
| Worktree | Alterações paralelas em badges, copy, theme, baselines e fixtures | Preservar; separar diff do worker |

Cada achado deve ser rotulado assim:

| Rótulo | Significado | Regra de conclusão |
| --- | --- | --- |
| `EVIDÊNCIA` | Fato reproduzido em código, contrato ou teste | Citar arquivo, símbolo, comando e saída observável |
| `HIPÓTESE` | Explicação ainda não confirmada | Testar com fixture sintética; não apresentar como causa |
| `ALVO` | Comportamento aceito para uma mudança futura | Marcar schema/rota como proposta até pinagem |
| `SEM-ESPECIFICAÇÃO` | Relato sem erro ou passo acionável | Registrar e não inventar bug |

A reclamação vaga inicial sobre Google não tem erro, tela, conta, build ou passo
reproduzível. Ela permanece `SEM-ESPECIFICAÇÃO`; não criar endpoint, mensagem ou
diagnóstico para ela.

## 3. Matriz de rastreabilidade F01–F13

`Sem backend` significa que a API deve ser verificada e preservada, não alterada.
`Condicional` exige reprodução sintética antes de abrir correção. As colunas de
apps apontam para o documento companheiro, que deve usar os mesmos IDs.

| ID | Relato | API: dono/necessário | iOS | Android | Classe |
| --- | --- | --- | --- | --- | --- |
| F01 | Adicionar livro pessoal a partir de título/capa do Club | `createUserBook`; usar edição `source`/`externalId`; sem endpoint novo | `UserBookView`, Search/Club handoff | `ProductRepository`, `SessionViewModel` | Sem backend |
| F02 | Notas compartilhadas que faltam mutuamente | Recurso de anotações estruturadas e projeção pública; compatibilidade legacy | `UserBookView`, `ClubVaultView` | `PersonalBookScreen`, `ClubScreens` | Correção/contrato |
| F03 | Pessoal 39/336, Club ranking/history 0 | Verificar baseline e lifecycle; API continua autoridade | `LibraryStore`, Club detail | `applyReadingRecord`, `loadClub` | Sem bug API confirmado |
| F04 | Privado versus Club(s), mesmo livro em vários Clubs | Autorização, audiência única e projeções por `clubBookId` | Editor de audiência | Editor de audiência | Correção/contrato |
| F05 | Log de leitura com página/reação/comentário | Extensão atômica de `recordReadingProgress` | `BookPageSheet`, UserBook | página e tela pessoal | Correção/contrato |
| F06 | Foto de perfil lateral | Receber referência normalizada; limite de imagem atual permanece | `AppSettings`, `AccountTabView` | `ProfileImageStore`, `AccountScreen` | Sem backend |
| F07 | Editor de crop/zoom/rotate | Aceitar resultado explícito; sem novo serviço de imagens | editor nativo iOS | editor nativo Android | Sem backend novo |
| F08 | Foto de Club falha ou não chega a membro | Testar `getClubImage`, auth, resposta/cache; correção só se prova causa | `ClubService`, `ClubsView` | `ProductRepository`, `ClubScreens` | Condicional |
| F09 | Medalha award aparece só como círculo azul | Catálogo/IDs/assets; sem URL de imagem | `BadgesView.coinArt` | `BadgesScreen` resource map | Sem backend |
| F10 | Sort/filter de biblioteca | Carregar páginas completas e filtrar localmente | `UserBookService`, `LibraryView` | `ProductRepository`, `ReadingScreens` | Sem backend |
| F11 | Status mostra `Con` em vez de `Concluído` | Nenhuma alteração de transporte | `LibraryStatusSlot` | `LibraryStatusSlot` | Sem backend |
| F12 | Dark mode positivo | Nenhuma alteração de transporte | `BookclubTheme`, telas | `Theme.kt`, telas | Regressão visual |
| F13 | Paused reading positivo | Preservar lifecycle `paused` e projeções | `UserBookView`, `LibraryStore` | `SessionViewModel`, `PersonalBookScreen` | Regressão |

Louvor explícito de qualquer lote vira requisito de regressão: preservar leitura
positiva, pausa, modo escuro, dados pessoais, estados vazios, labels completos,
acessibilidade e estabilidade da navegação enquanto as correções entram.

## 4. Dependências e gates

| Gate | Libera | Bloqueia | Evidência exigida |
| --- | --- | --- | --- |
| G0 — proveniência | qualquer execução | declarar deploy ou corrigir snapshot | hash, diff e status do contrato |
| G1 — OpenAPI | adaptações de transporte | models/clientes que adivinhem schema | operação ID, request/response e erros pinados |
| G2 — privacidade | F02/F04/F05 e UI de publicação | compartilhar nota legacy ou “todos os Clubs” | testes de dois usuários, dois Clubs e cross-access |
| G3 — leitura | F03/F05 | cálculo client-side de páginas Club | casos 39/336 e baseline registrado pelo servidor |
| G4 — imagem | F06/F07/F08 | declarar API culpada só pela foto | bytes/MIME/dimensões, auth, cache e falha observados |
| G5 — paridade | handoff para apps | concluir só com backend verde | iOS primeiro, Android depois e checks de cada plataforma |
| G6 — release | nenhum nesta rodada | deploy/assinatura | continua fechado; não há prova de build instalado |

As correções independentes de add-from-Club, filtros locais, EXIF, crop/zoom/
rotate, label, dark mode e paused reading podem começar antes de G2. A UI de
novas anotações, privacidade e log page/reaction/comment só começa depois de G1
e G2, com migração/compatibilidade testadas.

## 5. Evidência atual que orienta o trabalho

### 5.1 Livros, páginas e Club projection

No iOS, `UserBookView.save(page:finishing:)` está em
`app-ios/Bookclub/UserBookView.swift:788`, delega para
`LibraryStore.setPage` em `app-ios/Bookclub/LibraryModels.swift:710`, e o
`apply(record:)` instala o resultado por volta de `:1430`. O fluxo atual atualiza
o UserBook/ReadingRecord pessoal; não atualiza automaticamente um snapshot já
retido por Club detail.

No Android, `SessionViewModel.updateBookPage` está em
`app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1552` e
`applyReadingRecord` por volta de `:4189`. Ele também aplica o resultado no
acervo. `loadClub` por volta de `:2200` usa cache sem `force`; a tela usa esse
cache ao entrar. O plano de apps trata invalidação/refetch.

No backend, `club-books.repository.ts:listSharedForViewer` por volta de `:180–230`
faz join de outros Memberships `active`, ClubReadings com `outcome IS NULL` e
`lifecycle IN ('active','suspended')`, e UserBook pelo mesmo `userId+bookId`.
O `flatMap` elimina a linha sem reading; não é uma comparação direta ingênua.

`shared-reading-rounds.repository.ts` por volta de `:260` cria linhas `pending`
com `readingRecordId: null`. A listagem/histórico atual pode incluir pending como
`0`; isso é semântica de rodada, não prova de página pessoal perdida.

`club-readings.repository.ts` por volta de `:261` define import `after_import`
com baseline igual à página atual. Portanto import em 39 dá `trackedPages=0`; um
avanço para 40 dá 1. `club-readings.transitions.ts:229` propaga progresso só a
contextos sem outcome e lifecycle `active`; suspensão congela páginas, mas pode
continuar compartilhando notas.

Ranking em ambos os apps seleciona o último ClubReading `active` por membro; sem
active, fallback é rank 0/pages 0. Não calcular `trackedPages` com
`currentPage` no cliente.

### 5.2 Notas e privacidade existentes

`UserBook.notes` é um array ordenado de strings, uma linha global por owner/book.
Não há hoje audiência, página, timestamp ou reação por nota. O endpoint `/shared`
atual projeta o mesmo conjunto de notas para cada Club elegível da mesma edição.

O endpoint pode deixar de expor notas antigas após conclusão por seu filtro atual.
Notas próprias podem faltar em cold vault porque `listUserBooks` omite `notes` e
`getUserBook` hidrata apenas a tela pessoal; telas de vault usam `notes.orEmpty`.
Essa omissão é achado lateral de hidratação, não causa quando a nota própria já
está visível.

### 5.3 Imagens, badges e operação atual

Club image aceita JPEG, PNG, GIF, WebP, HEIC e HEIF, original até 3.000.000
bytes, e `GET /v1/clubs/{clubId}/image` autenticado devolve o data URL original.
Projeções usam referência compacta com `?v=revision`. A falha deve manter
iniciais; investigar seleção/upload/response/render/cache separadamente.

Badges têm catálogo de 36 IDs no backend, Android e iOS. O asset é bundled; não
há URL de imagem. Unknown ID usa fallback círculo azul. Verificar map/build antes
de concluir incidente.

## 6. Contrato de anotações estruturadas — alvo aceito

As rotas e schemas desta seção são `PROPOSTA`. O worker deve gerar e piná-los no
OpenAPI antes de adaptar clientes. Não usar estes nomes para afirmar que já
existem no snapshot.

### 6.1 Modelo e invariantes

Cada anotação pertence a um `owner/userBook` e tem:

| Campo | Regra |
| --- | --- |
| `id` | UUID imutável |
| `text` | opcional, no máximo 2.000 caracteres; trim só para validar; preservar texto salvo |
| `reaction` | opcional; enum case-sensitive `excited`, `moved`, `surprised`, `confused`, `sad` |
| validade | pelo menos texto não branco ou reaction |
| `createdAt`/`updatedAt` | UTC/RFC3339 emitido pelo servidor |
| `visibility` | `private` ou `club` |
| `clubBookId` | obrigatório só em `club`; deve ser o mesmo `Book` do UserBook |
| `page` | opcional; 0..`totalPagesSnapshot` inclusive; imutável |
| `totalPagesSnapshot` | capturado na criação do ReadingRecord correspondente; não recalcular depois |
| autoria | owner do UserBook; nunca editável por outro usuário |

Não incluir `userBookId` privado, `readingRecordId` privado ou IDs de segurança no
DTO público. A anotação mantém autoria, livro e página mesmo que o leitor avance,
resete, releia, pause ou conclua.

O default é `private`. Para `club`, o usuário escolhe exatamente um Club. Não há
“todos os Clubs”; publicar em outro Club exige nova ação explícita e nova
anotação/publicação. O mesmo livro pode ter publicações separadas em vários
ClubBooks.

### 6.2 Rotas propostas e operation IDs

| Estado | Método e caminho | operationId proposto | Autorização |
| --- | --- | --- | --- |
| `PROPOSTA` | `GET /v1/user-books/{userBookId}/annotations` | `listUserBookAnnotations` | owner; lista privadas e publicadas do owner |
| `PROPOSTA` | `POST /v1/user-books/{userBookId}/annotations` | `createUserBookAnnotation` | owner; default private; idempotency |
| `PROPOSTA` | `PATCH /v1/user-books/{userBookId}/annotations/{annotationId}` | `updateUserBookAnnotation` | owner; não muda autoria/página; mudança de audience explícita |
| `PROPOSTA` | `DELETE /v1/user-books/{userBookId}/annotations/{annotationId}` | `deleteUserBookAnnotation` | owner; idempotency body |
| `PROPOSTA` | `GET /v1/clubs/{clubId}/club-books/{clubBookId}/annotations` | `listClubBookAnnotations` | Membership ativa, ClubBook válido; projeção pública atual |
| existente, a estender | `POST /v1/reading-records/{readingRecordId}/progress` | `recordReadingProgress` | owner do record; progresso e anotação atômicos |

As listagens usam o padrão existente `items`, `page`, `limit`, `hasNextPage` e
paginação segura. O endpoint público retorna apenas publicações `club` daquele
ClubBook; nunca retorna `private` ou conteúdo de outro ClubBook.

### 6.3 Exemplos seguros

Exemplo de criação privada; os IDs são fictícios e não são tokens:

```http
POST /v1/user-books/11111111-1111-4111-8111-111111111111/annotations
Authorization: Bearer <redacted>
Content-Type: application/json
```

```json
{
  "text": "A narradora mudou de ideia neste capítulo.",
  "reaction": "surprised",
  "visibility": "private",
  "page": 39,
  "clientMutationId": "22222222-2222-4222-8222-222222222222"
}
```

```json
{
  "id": "33333333-3333-4333-8333-333333333333",
  "text": "A narradora mudou de ideia neste capítulo.",
  "reaction": "surprised",
  "visibility": "private",
  "clubBookId": null,
  "page": 39,
  "totalPagesSnapshot": 336,
  "createdAt": "2026-09-09T22:00:00Z",
  "updatedAt": "2026-09-09T22:00:00Z"
}
```

Exemplo de publicação em um Club selecionado:

```json
{
  "text": "Quero conversar sobre este final.",
  "reaction": "moved",
  "visibility": "club",
  "clubBookId": "44444444-4444-4444-8444-444444444444",
  "page": 120,
  "clientMutationId": "55555555-5555-4555-8555-555555555555"
}
```

```json
{
  "items": [
    {
      "id": "66666666-6666-4666-8666-666666666666",
      "author": { "id": "member-b", "name": "Leitora B", "image": null },
      "text": "Quero conversar sobre este final.",
      "reaction": "moved",
      "page": 120,
      "createdAt": "2026-09-09T22:01:00Z"
    }
  ],
  "page": 1,
  "limit": 20,
  "hasNextPage": false
}
```

O DTO público omite `visibility` quando o endpoint já é Club-scoped ou pode
mantê-lo como `club`; não inferir `private` de ausência. A resposta de owner
retém a distinção para ações de editar, excluir e publicar novamente.

### 6.4 Regras de autorização e ciclo de vida

1. Verificar que o UserBook pertence ao bearer.
2. Verificar que o ClubBook existe, é do Club informado e usa o mesmo `Book`.
3. Para criar/editar uma publicação Club, exigir Club aberto e ClubBook disponível,
   além de Membership ativa; para ler, usar a projeção autorizada vigente.
4. Permitir discussão sem ClubReading ativo; leitura não redireciona página.
5. Club fechado/arquivado torna conteúdo somente leitura conforme a política do
   recurso; leitura permitida enquanto o acesso ainda existir.
6. Suspended/completed/withdrawn ReadingRecord não apaga publicação enquanto o
   owner e Membership continuarem elegíveis.
7. Saída do membro ou exclusão do Club despublica conteúdo Club e retém uma cópia
   privada do owner.
8. Exclusão do UserBook segue as travas existentes e remove anotações em cascata
   quando a exclusão autorizada ocorrer.
9. Restriction/blocking aplica as mesmas fronteiras de segurança já existentes;
   não revelar nome, imagem ou nota mascarada.
10. Um relatório `shared_note` aponta para Club/ClubBook/Membership e captura a
    evidência visível no servidor; nunca enviar texto privado ou UserBook ID.

## 7. Extensão do log page/reaction/comment

`recordReadingProgress` continua recebendo página absoluta. Acrescentar, em
schema proposto, um objeto opcional `annotation` com `text`, `reaction`,
`visibility` e `clubBookId`. O servidor:

1. valida página contra o snapshot do record;
2. valida ownership do ReadingRecord e UserBook;
3. valida o ClubBook e Membership quando `visibility=club`;
4. captura a página do request na anotação, sem derivar de progresso posterior;
5. grava ProgressEntry e Annotation na mesma transação;
6. devolve o `APIReadingRecord` atual, preservando o shape existente;
7. exige payload idêntico ao repetir o mesmo `clientMutationId`;
8. não grava nenhum lado se a validação/autorização falhar.

Caller page-only continua válido. Uma anotação privada standalone pode usar a
rota de owner e, opcionalmente, um `readingRecordId` somente no request privado;
o servidor verifica o mesmo Book e salva apenas o snapshot público seguro. Uma
anotação Club pode referir outra leitura do mesmo Book, desde que a audiência
seja explicitamente validada.

Retry sem resposta usa o mesmo ID e body. Se a primeira chamada foi aceita e a
resposta/refresh falhou, fazer GET para confirmar antes de tentar POST novamente.
Não adicionar replies, likes, feed global, push ou WebSocket nesta entrega.

## 8. Compatibilidade e migração sem perda

O array legacy `UserBook.notes` permanece legível e gravável pelos clientes
instalados, sempre privado na UI pessoal. Não tentar inferir página, timestamp,
reaction ou audiência de strings antigas. Não auto-publicar, duplicar ou apagar
notas antigas.

Na virada coordenada do recurso, `/shared` deixa de expor `UserBook.notes` legacy
e mantém `notes: []` no schema atual para clientes antigos não quebrarem. Rating,
`trackedPages` e restriction mantêm a semântica atual. A UI nova mostra notas
legacy como privadas e anotações estruturadas juntas, com ações diferentes.

O worker deve escolher esta transição explícita e cobri-la:

| Cliente/estado | Leitura | Escrita | Exposição |
| --- | --- | --- | --- |
| instalado antigo | `notes` legacy | PATCH de `notes` | conforme endpoint antigo até rollout |
| cliente novo, nota antiga | hidrata `getUserBook` | PATCH legacy privado | nunca em nova listagem pública |
| cliente novo, anotação nova | rota estruturada | owner create/patch/delete | private ou Club escolhido |
| Club após rollout | `annotations` Club | ações explícitas | apenas audiência autorizada |

`listUserBooks` continuar omitindo notes exige hidratação de detalhe antes de
editar. Não declarar “migração completa” se o worker apenas alterou o cliente.

## 9. HTTP, erros e idempotência

Os códigos abaixo são categorias de decisão e só viram resposta pinada quando o
OpenAPI gerado confirmar o padrão já publicado. Não inventar código novo para
substituir o envelope existente `{code,message}`.

| Situação | Status a documentar após confirmação | Código candidato existente |
| --- | --- | --- |
| JSON inválido, enum, texto vazio ou limite | 400 | `BAD_REQUEST`, `INVALID_BODY`, `INVALID_PARAMS` |
| bearer ausente/expirado | 401 | `UNAUTHORIZED`, `TOKEN_EXPIRED` |
| Membership/owner sem permissão | 403 | `FORBIDDEN`, erro de membership existente |
| UserBook/ClubBook/anotação ausente | 404 | `NOT_FOUND`, `CLUB_BOOK_NOT_FOUND`, `MEMBERSHIP_NOT_FOUND` |
| ID repetido com payload alterado | 409 | `IDEMPOTENCY_KEY_REUSED` |
| conflito de leitura/lifecycle | 409/422 conforme padrão do endpoint | `INVALID_READING_RECORD_TRANSITION` ou código pinado |
| rate limit | 429 | envelope existente |

O cliente decodifica primeiro o envelope, preserva código desconhecido e nunca
ramifica em `message`. Mutation ID é UUID por intenção, persiste até desfecho,
repete apenas falha de transporte sem resposta e não é reutilizado com payload
alterado ou após três dias.

## 10. Fases e tarefas de API

### Fase A — contrato e baseline

#### API-00 — fixar proveniência e escopo

**Dono:** Astra aprova escopo; Luna verifica arquivos e prepara mudança.  
**Depende de:** nenhum.  
**Arquivos:** `contracts/README.md`, `contracts/bookclub-api-v1.openapi.json`,
`../bookclub-api/openapi/v1/openapi.json` (leitura), este plano.

1. Registrar o source revision e SHA atuais.
2. Rodar `scripts/contracts/check-bookclub-api.sh` na raiz.
3. Inspecionar o diff do snapshot; não sincronizar moving branch.
4. Se houver mudança necessária, usar somente a forma documentada:
   `./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision 1bfc4be5435ee9ffc248fdccaa9eb94452805060`.
5. Reexecutar check e registrar exit code/hash.

**Done:** origem, hash, diff e ausência de deploy estão registrados; o check
existente passa ou a tarefa fica `blocked` com a saída exata.

#### API-01 — mapa de operação e erro

**Dono:** Luna.  
**Depende de:** `API-00`.  
**Arquivos/símbolos:** `contracts/...openapi.json`; `app-ios/Bookclub/APIClient.swift`,
`app-ios/Bookclub/ClubContractTransport.swift`; Android
`app-android/.../core/network/OperationId.kt`, `ApiClient.kt`.

1. Enumerar operation IDs existentes para UserBook, progress, shared, image,
badges e safety.
2. Comparar método, caminho, body, status e envelope entre snapshot e clients.
3. Marcar cada nova rota desta proposta como ausente até ser gerada.
4. Verificar que status 200/201/202/204, DELETE JSON, enum case-sensitive e
   `Set-Auth-Token` continuam tratados.

**Done:** tabela de operação contém todos os IDs, nenhum client monta URL fora do
boundary e cada divergência tem correção ou justificativa.

### Fase B — livro e notas existentes

#### API-02 — add-from-Club e hidratação legacy

**Dono:** Luna.  
**Depende de:** `API-01`; não depende de F02.  
**Arquivos/símbolos:** backend `src/modules/v1/user-books/user-books.routes.ts`,
`user-books.services.ts`; clients `createUserBook`, `getUserBook`, `notes`.

1. Usar a identidade da mesma edição: `source="google_books"` e `externalId`.
2. Reutilizar `POST /v1/user-books` (`createUserBook`), aceitando 200 replay e
   201 criação, com `clientMutationId`.
3. Não criar busca por título, endpoint de capa, participação Club ou início de
   leitura; título/capa são apresentação da seleção já carregada.
4. Garantir que o detalhe owner hidrata `notes` antes de editar.
5. Preservar o legacy PATCH privado para clientes instalados.

**Done:** contrato existente é suficiente para add-from-Club; teste de replay e
edição de nota própria passa; não existe endpoint inventado.

#### API-03 — anotações estruturadas e privacidade

**Dono:** Luna.  
**Depende de:** `G1`, `API-01`, decisão de compatibilidade da seção 8.  
**Arquivos novos/afetados propostos:** módulo backend `src/modules/v1/annotations/`
ou localização equivalente do backend; `openapi/v1/openapi.json`; schemas,
presenters, routes, repositories e testes do módulo.

1. Modelar tabela/relação por owner/UserBook e índice por ClubBook/audience.
2. Implementar as cinco rotas propostas com operation IDs únicos.
3. Enforçar invariantes de Book, Membership, Club lifecycle e restrictions.
4. Implementar owner list com private+Club do owner e public list Club-scoped.
5. Implementar update/delete autorais, sem editar author/page histórico.
6. Fazer despublicação ao sair do Club preservando cópia privada.
7. Manter `notes: []` legacy na projeção pública coordenada.
8. Atualizar OpenAPI gerado, snapshot e README de provenance na mesma mudança.

**Done:** dois usuários e dois Clubs provam isolamento; os DTOs públicos não têm
IDs privados; schema gerado e snapshot têm operation IDs e erros; testes de
retenção/despublicação passam.

#### API-04 — migração/compatibilidade observável

**Dono:** Luna.  
**Depende de:** `API-03`.  
**Arquivos:** testes de endpoint UserBook/Club shared/annotations; presenters
legacy; fixtures sintéticas.

1. Criar usuário A com legacy note privada e usuário B com outra nota.
2. Confirmar que nenhuma nota legacy aparece no novo Club projection.
3. Criar anotação privada e comprovar que nenhum Club a recebe.
4. Publicar explicitamente em Club A; comprovar que Club B não recebe.
5. Publicar a mesma edição em Club B por ação separada; comprovar dois
   `clubBookId` e ausência de broadcast implícito.
6. Verificar restrição e saída do Club sem apagar a cópia privada.

**Done:** cada cenário tem response body seguro, status/código, usuário/Club
sintético e comando reexecutável; nenhuma migração inferida ou destrutiva.

### Fase C — progresso e log

#### API-05 — progresso atômico com anotação

**Dono:** Luna.  
**Depende de:** `API-03`, `G3`.  
**Arquivos/símbolos:** backend reading-records routes/services/repository;
`recordReadingProgress`; schemas/presenter; testes de transação.

1. Acrescentar objeto opcional ao body existente sem quebrar page-only.
2. Validar page e snapshot antes de persistir qualquer lado.
3. Gravar ProgressEntry e Annotation em uma transação.
4. Retornar o shape atual de ReadingRecord e exigir GET após refresh perdido.
5. Cobrir progress 39 de 336, avanço 40 e regressão 39 como entradas absolutas.
6. Cobrir import `after_import` com Club tracked 0 e avanço tracked 1.
7. Cobrir suspensão: notas visíveis, páginas congeladas conforme regra.

**Done:** falha de validação deixa ambos sem linha; replay idempotente deixa uma
linha; caller page-only permanece verde; `trackedPages` é calculado no servidor.

#### API-06 — ranking/history não inventados

**Dono:** Luna.  
**Depende de:** `API-05`.  
**Arquivos:** `club-books.repository.ts:listSharedForViewer`,
`club-readings.repository.ts`, `club-readings.transitions.ts`, ranking/history
services e testes de integração.

1. Rodar fixture com página pessoal 39/336 e Club baseline 39.
2. Confirmar `trackedPages=0`, não 39, no Club projection.
3. Avançar página a 40 e confirmar `trackedPages=1`.
4. Criar pending sem readingRecord e confirmar que history/ranking não finge
   uma leitura pessoal ativa.
5. Confirmar fallback rank 0/pages 0 sem ClubReading active.
6. Confirmar que suspended não recebe nova página, mas pode manter anotação
   pública conforme regra de Club.

**Done:** evidência diferencia semântica correta de incidente; não há cálculo
client-side nem correção API sem falha reproduzida.

### Fase D — imagens, badges e segurança observável

#### API-07 — Club image member cold load

**Dono:** Luna.  
**Depende de:** `G0`; condicional para correção.  
**Arquivos/símbolos:** backend `src/modules/v1/clubs/club-images.ts`,
`clubs.schemas.ts`, `clubs.routes.ts`; `getClubImage`; clients de cache.

1. Usar fixture sintética com membro A e membro B do mesmo Club.
2. Testar upload/replace/remove e referência compacta com revision.
3. Testar membro B em cold load autenticado, sem assumir cache de A.
4. Testar failure/retry e status 404 sem remover identidade do Club.
5. Testar JPEG/PNG/GIF/WebP/HEIC/HEIF quando o ambiente suporta o tipo.
6. Medir bytes decodificados ≤3.000.000 e respeitar o body limit de 4.500.000
   bytes (aproximadamente 4 MB de base64, conforme o boundary atual); registrar
   MIME e dimensões antes/depois.
7. Se falhar, localizar etapa: seleção, limite, request, response, auth, decode,
   cache ou render. Só então abrir correção.

**Done:** todos os casos têm causa localizada ou status `inconclusive`; nenhuma
foto real ou nova image service foi introduzida.

#### API-08 — avatar e EXIF como boundary

**Dono:** Luna apenas para verificar contrato; implementação principal é dos apps.  
**Depende de:** `API-07`.  
**Arquivos:** backend account schema/routes; iOS `AppSettings.swift:138–300`;
Android `ProfileImageStore.kt:18–105`.

1. Confirmar que account image aceita string até 2.048 e não exige transformação
   no servidor.
2. Não mudar API para compensar rotação EXIF; normalizar uma vez no cliente.
3. Registrar que editor manual é feature de app e preserva bytes Club sem edição.

**Done:** API permanece sem mudança; o handoff de apps contém cases EXIF 1–8,
front-camera e retry de avatar.

#### API-09 — catálogo de badges e fallback seguro

**Dono:** Luna para auditoria.  
**Depende de:** `G0`; código de badges paralelo no worktree deve ser preservado.  
**Arquivos:** backend `badges.catalogue.ts`, `badges.repository.ts`,
`badges.routes.ts`; iOS `Badges.swift`, `BadgesView.swift`; Android
`BadgesScreen.kt`, `BadgeArtworkResourceTest`.

1. Comparar exatamente 36 IDs no backend, iOS e Android.
2. Comparar IDs com nomes de asset PNG/drawable e build mapping.
3. Simular known earned, known locked e unknown ID.
4. Confirmar que unknown renderiza placeholder circular acessível e não é
   interpretado como medalha award conhecida.
5. Confirmar `GET /v1/badges` e `POST /v1/badges/{badgeId}/seen` permanecem
   server-authoritative, sem inferência local, polling, claim ou push novo.

**Done:** catálogo/map/build estão alinhados ou a divergência tem ID exato e
status `inconclusive`; nenhum ID imutável é renomeado.

### Fase E — segurança, fechamento e handoff

#### API-10 — safety report e evidência pública

**Dono:** Luna.  
**Depende de:** `API-03`, `API-04`.  
**Arquivos:** backend `src/modules/v1/safety/safety.routes.ts`,
`safety.services.ts`, tests `tests/modules/safety/safety.endpoint.test.ts`;
OpenAPI `createSafetyReport`.

1. Reportar uma anotação pública com alvo Club/ClubBook/Membership.
2. Confirmar captura server-side do texto visível, sem texto no request.
3. Rejeitar anotação privada, membro fora do Club, ClubBook errado e withdrawn.
4. Repetir retry com mesmo ID/body e editar draft com novo ID.
5. Verificar `notesRestricted` mascara conteúdo e não remove rating/page permitido.

**Done:** testes de evidence capture, privacy, restriction, retry e quota passam;
nenhuma private note entra em log/request/receipt.

#### API-11 — contrato final e pacote de evidências

**Dono:** Astra revisa após relatório final; Luna entrega evidência única.  
**Depende de:** todas as tarefas requeridas e G5.  
**Arquivos:** snapshot/README, testes e diffs próprios do worker.

1. Regenerar OpenAPI pelo comando existente no backend, se mudança foi aprovada:
   `pnpm openapi:generate` em `../bookclub-api/`.
2. Rodar `pnpm check` no backend irmão quando alterações de API existirem.
3. Rodar `scripts/contracts/check-bookclub-api.sh` na raiz.
4. Comparar diff contra a revision/sha declarada; anotar qualquer mudança ampla.
5. Entregar status por F-ID e por tarefa, com comando, exit code e evidência
   observável.

**Done:** não há rota/schema proposta sem “gerada + pinada + testada”; o handoff
completo está preenchido; pendências permanecem abertas explicitamente.

## 11. O que fica fora da API

| Item | Decisão |
| --- | --- |
| F01 add-from-Club | Reusar `createUserBook` existente; sem busca/capa nova |
| F06/F07 EXIF/editor | Normalização e editor nativos nos apps; API recebe resultado aceito |
| F09 medalha | Catálogo/assets bundled; sem image URL ou artwork service |
| F10 filtros | Carregar todas as páginas e filtrar/sortear localmente |
| F11 label | Corrigir layout/copy nos apps; não abre campo de status na API |
| F12 dark mode | Tokens e temas dos apps; sem transporte |
| F13 paused | Preservar lifecycle e projeção; sem endpoint novo |
| elogios | Regressão obrigatória nos testes; sem API |
| Google vago | `SEM-ESPECIFICAÇÃO` até caso reproduzível |
| realtime/offline sync | Sem WebSocket, delta, ETag ou merge novo; refresh em entrada/resume/pull |

## 12. Inventário de evidências visuais

Screenshots são referências de comparação e nomes de estado; não substituem
contrato, teste ou prova de build. Não usar conteúdo de conta real.

| Estado | Referência |
| --- | --- |
| Feedback reading EN/light | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/ReadingFeedbackEnglishLightPreview_reading-feedback-en-light_f1ce652f_0.png` |
| Feedback reading PT/large | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/ReadingFeedbackPortugueseLargeTextPreview_reading-feedback-pt-large-text_6ae504ff_0.png` |
| Library PT/large | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/LibraryAllPortugueseLargeTextPreview_library-all-pt-large-text_9841cd82_0.png` |
| Library EN/light | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/LibraryAllEnglishLightPreview_library-all-en-light_66ed6c3f_0.png` |
| Account PT/dark | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/AccountPortugueseDarkPreview_account-pt-dark_882eb063_0.png` |
| Badge unknown/zero | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesZeroEarnedPortugueseLightPreview_badges-zero-earned-pt-light_9d6b2f99_0.png` |
| Badge known/detail | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesDetailPortugueseLightPreview_badges-detail-pt-light_fd734e52_0.png` |
| Club detail | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/ClubDetailSpacingPreview_club-detail-spacing-pt-large_9c7e0700_0.png` |

O caminho deve continuar sendo verificado com `rg --files app-android/app/src/screenshotTestDebug/reference | rg 'ClubDetailSpacing'` antes de uma revisão visual. Screenshots continuam referência, não contrato.

## 13. Protocolo de worker obrigatório

Este protocolo é parte do plano e deve ser repetido no handoff de cada fase.

1. Astra é orquestrador, dono de escopo, arquitetura, revisão e avaliação final.
2. Luna implementa, edita, testa e corrige; usar `gpt-5.6-luna` com `xhigh` por
   padrão e `max` para fase difícil; nunca `low` ou `medium`.
3. Abrir worker fresco com `fork_turns="none"`, objetivo delimitado, arquivos
   donos, gate/dependências, seções relevantes e critérios de aceite.
4. Um worker cuida de uma fase acoplada. Paralelizar apenas fases independentes
   com benefício claro; não fazer delegação recursiva.
5. Worker lê este documento, `AGENTS.md`, `CONTEXT.md`, `contracts/README.md`,
   regras do backend e os testes afetados antes de editar.
6. Worker verifica o lote inteiro delimitado e retorna uma única vez; não abre
   loop de perguntas, progresso ou revisão.
7. Astra inspeciona diff real, testes e observáveis no fim; não aceita a alegação
   “feito” sem evidência.
8. Se incompleto, preservar arquivos/evidência e encerrar/parar o worker se a
   ferramenta permitir. Não declarar deleção de contexto se não houver suporte.
9. Para correção, abrir worker novo e fresco com lista compacta e bounded de
   ajustes; não devolver revisão a worker encerrado nem reutilizar histórico inteiro.
   Com este toolset, usar interrupt/stop quando disponível e nunca afirmar hard
   deletion de contexto quando a ferramenta não suportar isso.
10. Segredos, produção, assinatura e destruição exigem autoridade própria; o plano
    termina o trabalho independente e registra bloqueio exato.

### Template de handoff para cada worker

```md
Worker: Luna / gpt-5.6-luna / xhigh ou max
Fork: fresco; fork_turns=none
Fase/tarefas: API-__ até API-__
Arquivos autorizados: ...
Arquivos somente leitura: ...
Gates satisfeitos: G0=..., G1=...
Contrato/schema assumido: revision/hash/operation IDs ...
Passos executados: ...
Testes/comandos: comando — exit code — observável
Diff próprio: arquivos e símbolos
F01–F13: status individual
Pendências/bloqueios: motivo exato e próxima ação autorizada
Handoff: pronto para revisão Astra / worker novo necessário
```

## 14. Checklist de auditoria final

Antes de declarar a fase concluída, marcar cada item:

- [ ] O arquivo alterado está dentro do escopo autorizado.
- [ ] O snapshot e a source revision foram verificados.
- [ ] Toda rota nova está `PROPOSTA` até OpenAPI gerado e pinado.
- [ ] Toda resposta usa envelope de erro e status documentado.
- [ ] Idempotency ID e retry de resposta perdida foram testados.
- [ ] Teste com dois usuários e dois Clubs não expõe nota privada.
- [ ] Nota legacy permanece íntegra e privada.
- [ ] Página é absoluta; baseline e `trackedPages` vêm do servidor.
- [ ] Pending/suspended/terminal têm casos separados.
- [ ] Imagem Club preserva bytes/MIME/dimensões sem edição explícita.
- [ ] Avatar EXIF/editor ficou nos apps; nenhum serviço novo foi inventado.
- [ ] Catálogo de 36 badges e fallback unknown foram comparados.
- [ ] Safety report nunca envia texto privado.
- [ ] F01, F03, F06, F07, F09, F10, F11, F12 e F13 estão `verified-nochange`
      ou `added`, com prova.
- [ ] Nenhum elogio foi perdido como requisito de regressão.
- [ ] Comandos têm exit code e saída observável anexados.
- [ ] Pendência de deploy/build instalada continua explícita.
- [ ] Não houve deploy, assinatura, token, credencial ou usuário real.

### Formato obrigatório do relatório final

Para cada F-ID, usar exatamente um status: `fixed`, `added`,
`verified-nochange`, `inconclusive` ou `blocked`.

```md
F02 — added
Arquivos: ...
Comando e exit code: ...
Evidência observável: ...
Dependência/gate: ...
Motivo de qualquer pendência: ...
Próximo handoff: ...
```

Não marcar a tarefa completa enquanto requisito obrigatório estiver aberto. O
relatório deve incluir também o caminho do plano companheiro e qualquer diferença
que o worker de apps precise implementar para fechar a paridade.
