# Plano de execução de feedback — apps iOS e Android

Data do evento: `2026-09-09`  
Escopo deste arquivo: execução de produto nos dois apps nativos; documentação de
trabalho, sem implementação nesta rodada.  
Arquivo companheiro: [plano de API](2026-09-09-feedback-api-execution-plan.md).

## 1. Missão e autoridade

Este plano converte F01–F13 em mudanças verificáveis para Swift/SwiftUI e
Kotlin/Compose. O iOS é a autoridade de comportamento, copy, estado, navegação,
layout e persistência. Android implementa a mesma experiência observável usando
primitivos nativos.

Fontes obrigatórias antes de comportamento, navegação, API ou persistência:

1. `AGENTS.md` e `CONTEXT.md` nas seções necessárias;
2. `app-ios/AGENTS.md` e `app-android/AGENTS.md`;
3. `docs/product/README.md` e linhas relevantes de `docs/product/screen-matrix.md`;
4. `design-system/design-tokens.json` e `design-system/platforms/android.md`;
5. implementação e testes atuais em `app-ios/Bookclub/` e `BookclubTests/`;
6. contrato `contracts/bookclub-api-v1.openapi.json`.

O plano não autoriza deploy, assinatura, credenciais, tokens, dados reais, push,
WebSocket, nova image service ou mudança destrutiva de legacy notes. Nenhuma
conclusão de build instalado é válida sem proveniência de build/deploy.

## 2. Proveniência e classificação do trabalho

| Dado | Valor confirmado | Como o worker usa |
| --- | --- | --- |
| Backend revision do contrato | `1bfc4be5435ee9ffc248fdccaa9eb94452805060` | Transport boundary atual |
| Snapshot SHA-256 | `dd31099f88f754c8e6d1864d66f090f8c8779653fd4aaffc91748f0e984fc875` | Verificação pré/pós |
| Context pin antigo | `6b2581332435a197453d509623d9636bad0f7c19` | Stale; não substituir snapshot atual |
| Deploy/build instalado | Não confirmado | Incidente live permanece `inconclusive` |
| Worktree | Alterações não relacionadas em badges/copy/theme/baselines/fixtures | Preservar e separar diff |

Use quatro rótulos no relatório: `EVIDÊNCIA` para fatos observados, `HIPÓTESE`
para causa ainda não testada, `ALVO` para comportamento aceito e
`SEM-ESPECIFICAÇÃO` para relato sem reprodução. A queixa inicial vaga sobre
Google é `SEM-ESPECIFICAÇÃO`; não criar um erro ou fluxo inventado.

Elogios são contratos de regressão. Toda correção deve preservar o que já foi
positivo sobre leitura, pausa, dark mode, navegação, conteúdo, fallback,
acessibilidade e estado carregando.

## 3. Rastreabilidade F01–F13

| ID | Alvo de produto | iOS — dono | Android — paridade | Dependência API |
| --- | --- | --- | --- | --- |
| F01 | Adicionar UserBook a partir de Club title/cover | `ClubsView`, `UserBookView`, `LibraryStore` | `ClubScreens`, `ProductRepository`, `SessionViewModel` | Existing `createUserBook`; sem endpoint novo |
| F02 | Notas próprias faltantes na visão compartilhada | `UserBookView`, `ClubVaultView`, services | `PersonalBookScreen`, `ClubScreens`, repository | G2: annotations/legacy boundary |
| F03 | 39/336 pessoal versus Club baseline/ranking/history 0 | `LibraryModels`, `ClubDetailView` | `SessionViewModel.loadClub/appReadingRecord` | Server baseline; sem cálculo cliente |
| F04 | private versus um Club escolhido, vários Clubs same book | editor de annotation/audience | editor de annotation/audience | G2 e autorização |
| F05 | page + reaction + comment reading log | `BookPageSheet`, `UserBookView` | page sheet/personal screen | API atomic progress+annotation |
| F06 | Avatar sideways auto rotate | `AppSettings.swift`, `AccountTabView` | `ProfileImageStore.kt`, `AccountScreen.kt` | Sem mudança API |
| F07 | Crop/zoom/rotate editor | PhotosPicker/editor SwiftUI/UIKit | picker/editor Compose/Android | Sem serviço novo |
| F08 | Club image failed/missing member | `ClubsView`/image cache | `ProductRepository`/`ClubScreens` | Condicional: testar `getClubImage` |
| F09 | Award badge só círculo azul | `BadgesView.coinArt`, catalog | `BadgesScreen` map/drawable | Sem URL; 36 IDs |
| F10 | sort/filter date/year/A-Z/genre | `UserBookService`, `LibraryView` | `ProductRepository`, `ReadingScreens` | Local após all pages |
| F11 | `Con` vira `Concluído` | `LibraryStatusSlot` | `LibraryStatusSlot` | Sem mudança API |
| F12 | positivo em dark mode | `BookclubTheme.swift` e telas | `Theme.kt` e telas | Sem mudança API |
| F13 | positivo em paused | `LibraryStore`, `UserBookView` | `SessionViewModel`, `PersonalBookScreen` | Preservar status |

## 4. Evidência técnica atual

### 4.1 Stale Club detail após salvar página pessoal

No iOS, `UserBookView.save(page:finishing:)` em
`app-ios/Bookclub/UserBookView.swift:788` chama
`LibraryStore.setPage` em `app-ios/Bookclub/LibraryModels.swift:710`; o resultado
passa por `apply(record:)` perto de `:1430` e atualiza apenas livros pessoais.
`ClubDetailView` constrói snapshot em `app-ios/Bookclub/ClubsView.swift:3232`.
O `.task(id: clubID)` em `ClubsView.swift:3868` também retorna quando já há
snapshot; o primeiro `onAppear` em `:3923` sai sem refresh, e entradas seguintes
podem refrescar. O trabalho é invalidar/refetch do Club afetado depois de
mutação pessoal e fazer refresh autoritativo para mudanças remotas de membro em
entrada, resume e pull.

No Android, `SessionViewModel.updateBookPage` em
`app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt:1552`
chama `applyReadingRecord` perto de `:4189`, mas `loadClub` perto de `:2200`
retorna cache quando `force=false`. As telas `ClubScreens.kt:612,2554,3220`
fazem `loadClub` na entrada; incluir gate de refresh sem corrida.

Não usar `currentPage` para calcular `trackedPages`. O backend já define baseline
e lifecycle. Entrada/resume/pull deve cancelar ou ignorar request velho por
geração/session, coalescer requests e instalar somente resposta ainda válida.

### 4.2 Notas, audience e hidratação

`UserBook.notes` é array legacy global por owner/book. O summary de
`listUserBooks` omite notes; `getUserBook` é a fonte do detalhe. O vault pode
mostrar `notes.orEmpty` sem hidratar, portanto corrigir essa lacuna como achado
lateral quando a nota própria não está visível. Não chamar isso de causa do F02
quando a nota já aparece no detalhe.

O endpoint legacy shared pode projetar as mesmas notas para Club(s) da mesma
edição e filtra alguns contexts por status. O alvo aprovado é: notas legacy
preservadas, privadas no rollout coordenado, e nova anotação estruturada com
audience explícita. Ver [plano de API](2026-09-09-feedback-api-execution-plan.md)
para schema/rotas `PROPOSTA`.

### 4.3 Fotos, badges e biblioteca

Android `ProfileImageStore.kt:18` e `:65` usam `BitmapFactory`, crop quadrado e
JPEG sem normalizar todos os oito EXIF. iOS `UIImage.squareThumbnail` em
`AppSettings.swift:138` desenha orientação e `profileImageReference` perto de
`:285` produz referência pequena. Normalizar uma vez no cliente antes do crop;
verificar iOS para não girar duas vezes.

Club original aceita JPEG/PNG/GIF/WebP/HEIC/HEIF até 3.000.000 bytes e é entregue
via referência autenticada; falha conserva iniciais. Não comprimir ou re-encodar
sem edição explícita do usuário.

Badge catálogo tem 36 IDs em backend/iOS/Android. `BadgesView.coinArt` perto de
`app-ios/Bookclub/BadgesView.swift:796` e resourceID perto de
`app-android/.../BadgesScreen.kt:985` usam assets bundled; unknown cai em círculo
azul. Verificar ID/build, sem inventar URL, award ou artwork.

Biblioteca já carrega páginas completas: iOS `UserBookService.listUserBooks` e
`listReadingRecords` em `UserBookService.swift:210–217`, Android
`ProductRepository.listUserBooks/listReadingRecords` em `:48–60`. Novos filtros
e sort são client-only. `LibraryStatusSlot` iOS `LibraryView.swift:491` e
Android `ReadingScreens.kt:1103` não devem sacrificar labels para caber em 48.

## 5. Decisões de produto que o worker deve aplicar

1. Anotação nova nasce `private`.
2. Publicar exige escolha deliberada de um único Club por publicação.
3. Mesmo livro em Clubs diferentes exige ações separadas; nunca broadcast.
4. Rating fica fora desta mudança.
5. Legacy notes continuam legíveis/escrevíveis e intactas; sem inferir metadata.
6. Nova anotação tem UUID, texto ≤2.000, reactions estáveis, UTC server, page
   imutável e snapshot do total; private IDs nunca aparecem em DTO público.
7. Page-only continua operação existente; page+annotation é atômico quando o
   contrato estiver gerado/pinado.
8. Club publication exige Membership ativa, Club aberto e ClubBook disponível da
   mesma edição; não exige ClubReading ativo.
9. Closed/archived é read-only conforme projeção; saída despublica e retém cópia
   private do owner.
10. Sem replies, likes, feed, push, WebSocket ou novo sync offline.
11. Biblioteca usa sort default `latestActivity`; filtros combinam status AND date
    AND genre; datas usam histórico completo e calendário local.
12. Perfil e Club image usam editor nativo apenas quando o usuário editar; cancel
    não faz network/cache mutation; falha mantém draft e avatar anterior.

## 6. Matriz de dependências e branch table

| Branch | Pode iniciar | Gate obrigatório | Resultado |
| --- | --- | --- | --- |
| B1 — F01 | imediatamente | snapshot/operation map | add-from-Club via `createUserBook` |
| B2 — F06/F07 | imediatamente | limite/avatar contract | EXIF e editor nativos |
| B3 — F08 | imediatamente | fixture de dois membros | fixar causa ou `inconclusive` |
| B4 — F09 | imediatamente | catálogo/build mapping | known asset + unknown fallback |
| B5 — F10/F11 | imediatamente | all-pages já existente | filtros locais e labels completos |
| B6 — F12/F13 | imediatamente | baseline visual e lifecycle | regressão preservada |
| B7 — F02/F04/F05 | depois de B1 API G1/G2 | contrato + testes privacy | UI estruturada iOS→Android |

| Estado de API | iOS | Android | Ação |
| --- | --- | --- | --- |
| Snapshot atual, sem annotations | manter legacy private; esconder publish | mesma leitura | não inventar route |
| Contract generated+pinned | models e service typed | operation map/Repository | iniciar UI estruturada |
| API accepted, refresh falha | mostra resultado local seguro e retry GET | mesma regra | nunca repostar automaticamente |
| API 401 atual bearer | limpar sessão e projections | igual | não confundir com 403 local |
| API 403/404/409 | manter draft, copy local, retry adequado | igual | não usar `message` para branch |
| live build não provado | status `inconclusive` | igual | pedir prova de build, não declarar resolvido |

## 7. Fases e tarefas por app

### Fase A — baseline e infraestrutura de estado

#### APP-00 — inventário e guardas

**Arquivos:** os dois `AGENTS.md`, `CONTEXT.md`, docs product, design tokens,
`contracts/...openapi.json`, worktree atual.  
**Passos:**

1. Registrar `git status --short` e não tocar nas mudanças existentes.
2. Rodar `scripts/contracts/check-bookclub-api.sh` na raiz.
3. Verificar `scripts/parity/check-product-parity.sh` como baseline; se falhar
   por alteração preexistente, separar a causa por arquivo.
4. Inspecionar símbolos de cada tarefa antes de editar.
5. Registrar screenshot names sem usar screenshot como contrato.

**Done:** baseline tem hash/status, diff preexistente listado e cada F-ID aponta
para path/símbolo do worker.

#### APP-01 — sessão, geração e invalidation de Club

**iOS:** `LibraryModels.swift:710`, `ClubDetailView` init `ClubsView.swift:3232`,
`refreshClubDetail`, `ClubsView.swift:3923`.  
**Android:** `SessionViewModel.kt:1552,2200,4189`, `ClubScreens.kt:612,2554,3220`.

1. Após set page/transition aceito, localizar todos Club readings do mesmo Book.
2. Invalidar apenas Club snapshots afetados e coalescer fetches por Club ID.
3. Revalidar em entrada, resume e pull-to-refresh; preservar last-valid durante
   loading e erro recuperável.
4. Cancelar ou ignorar respostas de geração anterior e de sessão anterior.
5. Em refresh falho, não apagar personal result nem inventar tracked pages.
6. Ao resolver 401 do bearer corrente, limpar sessão/projections; request velho
   não pode instalar sucesso depois de novo login.

**Done:** caso pessoal 39→40 atualiza Club detail depois do save e ao reentrar;
duas respostas invertidas não regridem estado; uma única request por geração é
observável nos testes.

### Fase B — independent fixes

#### APP-02 — F01 add-from-Club

**iOS:** `ClubsView.swift` selected book actions, `BookSearchService`,
`LibraryStore.insert`; `UserBookView` handoff.  
**Android:** `ClubScreens.kt`, `ProductRepository.createUserBook`,
`SessionViewModel` insertion.

1. Ação usa Book já exibido com title/cover e identidade da edição.
2. Enviar somente `POST /v1/user-books` com `source=google_books`,
   `externalId`, UUID `clientMutationId`.
3. Aceitar 200 reuse e 201 create; instalar retorno no store antes de abrir
   pessoal.
4. Não iniciar ReadingRecord, ClubReading, rating ou participação
   automaticamente.
5. Bloquear duplo tap, preservar retry ambíguo e não alterar busca.

**Done:** membro adiciona o livro do Club ao acervo pessoal em cold e warm state,
sem endpoint inventado; replay não duplica UserBook.

#### APP-03 — F06 normalização de avatar

**iOS:** `AppSettings.swift:138` `UIImage.squareThumbnail`,
`ProfileImageStore`, `AccountTabView.swift:344`.  
**Android:** `core/settings/ProfileImageStore.kt:18,65,89`,
`AccountScreen.kt` image picker/save.

1. Decodificar e normalizar orientation 1–8 antes de crop/re-encode.
2. Usar imagem assimétrica sintética com letras/canto colorido para detectar giro.
3. Testar front camera espelhada de acordo com orientação declarada; não aplicar
   mirror duas vezes.
4. Só instalar thumbnail local após PATCH `updateAccount` aceito.
5. Em falha, manter avatar anterior e draft/seleção disponível para retry.
6. Preservar limite de referência iOS ≤1900 chars e account API ≤2048 string.

**Done:** oito EXIF produzem a mesma orientação visual esperada em ambas as
plataformas, sem giro duplo; cancel e falha não mutam cache/server.

#### APP-04 — F07 editor nativo de imagem

**iOS:** `AccountTabView`, `AppSettings.ProfileImageStore`; Club edit/create em
`ClubsView.swift` (`loadClubImage`, save).  
**Android:** `AccountScreen.kt`, `ClubScreens.kt`, `ProfileImageStore.kt`.

1. Picker abre editor com crop quadrado, zoom e rotate 90°; preview é o resultado
   real a salvar.
2. Perfil mostra preview circular e salva output quadrado.
3. Club usa preview quadrado consistente com identidade exibida.
4. Cancelar não faz request e não altera cache.
5. Save envia somente output explicitamente editado; original Club permanece bytes,
   MIME e dimensões quando não houve edição.
6. Se compressão até 3 MB for necessária, mostrar preview resultante antes de
   confirmar; não reescrever silenciosamente.
7. Sem novas permissões; usar picker nativo existente.

**Done:** teste de cancel, save, failure/retry, crop/zoom/rotate e sem edição
passa em iOS e Android; output aceito pelo limite é o mostrado no preview.

#### APP-05 — F08 Club image cold/failure

**iOS:** `ClubsView.swift` image hydration/cache, `ClubService.getClubImage`;
`BookclubImageCache`.  
**Android:** `ProductRepository.getClubImage` por volta de `:839`,
`ClubScreens`, `BookclubBitmapCache`.

1. Membro B entra em cold load com referência compacta do membro A.
2. Requisitar via transporte autenticado e cachear por revision/reference.
3. Failure de decode/network/404 mantém Club title, initials e conteúdo.
4. Retry após corrigir recurso substitui só imagem aceita; não apaga Club.
5. Replace/remove invalida chave antiga; response velho não restaura arte.
6. Exercitar JPEG/PNG/GIF/WebP/HEIC/HEIF onde plataforma suporta; medir 3 MB.

**Done:** causa está localizada por etapa ou fica `inconclusive`; nunca trocar
para loader não autenticado ou declarar API bug apenas pela ausência visual.

#### APP-06 — F09 badges known/unknown

**iOS:** `Badges.swift` catalog, `BadgesView.swift:796` `coinArt`; `BookclubTests`.  
**Android:** `BadgesScreen.kt:985` resource map e `:1046` fallback,
`BadgeArtworkResourceTest`.

1. Comparar 36 IDs e hashes/names de assets entre backend/iOS/Android.
2. Testar known earned, known locked, unknown ID, zero-earned e 36/36 earned.
3. Unknown mostra círculo azul simples com label acessível de placeholder; não
   parecer award conhecido nem pedir URL.
4. Known usa asset bundled; não renderizar círculo se o asset existe mas map está
   quebrado — registrar ID/build e corrigir map.
5. Preservar mudanças paralelas de badges já presentes no worktree; não impor o
   plano antigo de badges.

**Done:** known/unknown têm render observável, catálogo/build mapping e testes
passam; nenhum award é inferido ou renomeado.

#### APP-07 — F10 filtros e sort locais

**iOS:** `UserBookService.swift:210–260`, `LibraryModels`, `LibraryView`;  
**Android:** `ProductRepository.kt:48–117`, `SessionViewModel` load, `ReadingScreens`.

1. Carregar `listUserBooks` e `listReadingRecords` até `hasNextPage=false` antes
   de publicar Library completa; erro de paginação não vira lista parcial.
2. Adicionar sort default `latestActivity`, depois `dateAdded` desc, `titleAZ`,
   `titleZA`.
3. Filtros mantêm statuses atuais/grid/list e adicionam gênero e um modo de data:
   `All`, `Unknown`, gênero único ou explicitamente multi se a UI o especificar;
   usar ano de conclusão ou range inclusivo de data, não ambos simultaneamente.
4. Rotular `Ano de conclusão` versus `Ano de publicação`; publicação usa
   `publishedDate` metadata separado.
5. Completion procura qualquer ReadingRecord concluído no histórico, inclusive
   reread pausado; livro casa uma vez mesmo com duas passagens qualificadas.
6. Range local é `[startOfDay, startOfNextDay)`; cobrir timezone, leap day e
   `publishedDate` ausente.
7. Gênero usa `mainCategory` fallback, trim/case/diacritic normalization e
   `Sem gênero informado`; não inventar taxonomia ou tradução de Google.
8. Mostrar counts, empty/filter-empty, reset, load error/retry e preservar sort
   durante refresh.

**Done:** 49+ livros sintéticos atravessam paginação; resultados e counts são
determinísticos em grid/list, pt/en e narrow/large font; filtro não usa server
query inexistente nem remove status future unknown.

#### APP-08 — F11 status label sem truncar

**iOS:** `LibraryView.swift:491` `LibraryStatusSlot`; status text em cards.  
**Android:** `ReadingScreens.kt:1037–1103` `LibraryStatus`/`LibraryStatusSlot`,
`Theme.kt` compact metrics.

1. Separar largura do label da métrica de 48 usada por progress/slot se necessário.
2. Renderizar `Concluído`/`Finished` completo em pt/en.
3. Preservar 48pt/48dp hit area e geometry do progressbar; não mudar globalmente
   `primitives.space.s6`.
4. Testar grid/list, título de uma e duas linhas, pt/en, narrow width e Dynamic
   Type/accessibility font.

**Done:** nenhuma tela mostra `Con`, texto completo cabe/reflui com semantics e
os cards mantêm alinhamento/geometry.

#### APP-09 — F12 dark mode positivo

**iOS:** `BookclubTheme.swift`, `HomeView`, `LibraryView`, `ClubsView`,
`UserBookView`, `AccountTabView`.  
**Android:** `ui/theme/Theme.kt` e telas correspondentes.

1. Comparar tokens com `design-system/design-tokens.json` antes de editar.
2. Verificar backdrop semântico, contraste, cards, progress, icons e primary
   action em dark.
3. Preservar texto, estado, ordering, hit targets e motion semantics.
4. Validar pt/en e large text; no hardcoded color em view.

**Done:** estados positivos (reading, finished, paused, added, saved) permanecem
claros e legíveis em dark iOS/Android; parity check não detecta token drift.

#### APP-10 — F13 paused reading

**iOS:** `LibraryModels` status mapping, `UserBookView` transitions/history,
`ClubDetailView` tape.  
**Android:** `SessionViewModel`, `PersonalBookScreen`, `ReadingScreens`.

1. Renderizar paused como live-but-inactive conforme copy/status existente.
2. Permitir resume somente quando server action autoriza.
3. Preservar página, notas, rating e history ao pausar/resumir.
4. Club projection suspensa congela tracked pages; notas públicas autorizadas
   continuam possíveis.
5. Testar refresh, cold launch, offline cached state e conflito server.

**Done:** pausa permanece visível, não vira completed/abandoned, progress não
anda sem ação aceita e reentrada não perde histórico.

### Fase C — novo recurso de anotações (iOS-first)

#### APP-11 — models/transport owner annotations

**Gate:** API G1/G2, OpenAPI gerado e snapshot pinado.  
**iOS:** service boundary e models em `UserBookService.swift`/arquivo typed
existente; `UserBookView`.  
**Android:** `OperationId.kt`, `ApiClient.kt`, `ProductRepository.kt`.

1. Adicionar models exatamente ao schema pinado, preservando enums case-sensitive.
2. Implementar owner list/create/patch/delete com mutation ID.
3. Renderizar legacy notes como private e structured entries em uma lista única,
   com audiência/ações claras.
4. Desabilitar editor até detail hydration completar; loading/retry não apaga
   draft.
5. Cancel não requesta; sucesso instala retorno; falha preserva draft.
6. Ambiguous retry repete mesmo ID/body; accepted+refresh failure faz GET.

**Done:** iOS compila/testa contra contract e nenhum DTO public contém private ID.

#### APP-12 — editor de audiência e cross-Club

**iOS:** `UserBookView`, Club selection sheet/route, `ClubVaultView`;  
**Android:** `PersonalBookScreen`, `ClubScreens`, native bottom sheet.

1. Default Private visível e selecionado.
2. CTA “Publicar no Club” abre seleção somente de Clubs elegíveis da mesma edição.
3. Exigir exatamente um Club; não oferecer “todos”.
4. Publicar em segundo Club é ação nova e explícita, sem alterar a primeira.
5. Private→Club exige confirmação/submit; Club→Private é ação explícita e
   mantém author/page histórico.
6. Restriction/blocking mascara dados e fecha ação; não mostrar placeholder como
   conteúdo editável.
7. Report de publicação usa target Club-scoped e nunca copia private note.

**Done:** usuário A/B e dois Clubs demonstram que cada publicação aparece só na
 audiência escolhida; editar/apagar é autor-only; cold load e reentrada mantêm
 a separação.

#### APP-13 — page + reaction + comment

**iOS:** `BookPageSheet`, `UserBookView.save(page:finishing:)`, `LibraryStore`;  
**Android:** page editor em `PersonalBookScreen`, `SessionViewModel.updateBookPage`.

1. Exibir página absoluta e annotation fields no mesmo save.
2. Reação enum: excited/moved/surprised/confused/sad.
3. Texto vazio sem reaction é inválido; texto ≤2.000.
4. Visibility começa private; Club selection é separado e explícito.
5. Sucesso instala ReadingRecord e annotation; progress card atualiza uma vez.
6. Falha parcial do transporte não mostra metade persistida; refresh posterior
   reconcilia.
7. Page-only existente continua sem annotation.
8. Não incluir replies/likes/feed/push.

**Done:** caso 39/336 com reaction+comment salva atomicamente; retry idempotente
não duplica; page-only, cancel, validation, 401/403/409 e offline têm estados
observáveis.

#### APP-14 — Club list/refresh de annotations

**iOS:** `ClubVaultView`, `ClubDetailView`, `ClubsView` service cache.  
**Android:** `ClubScreens`, `ProductRepository`, `SessionViewModel` shared keys.

1. Carregar somente `listClubBookAnnotations` para o Club/Book atual.
2. Paginar até fim; last-valid fica durante refresh.
3. Excluir viewer próprio da lista pública quando contrato o exigir; own copy
   continua na owner view.
4. Honor `notesRestricted`/profile restrictions e limpar cache mascarado.
5. Reportar publicações visíveis com IDs Club-scoped.
6. Invalidate após create/edit/delete e ao sair/entrar/resume.

**Done:** Club A não mostra publicação Club B; erro preserva rows válidas e oferece
retry; saída remove publicação pública sem apagar a private owner copy.

### Fase D — parity Android

#### APP-15 — portar resultado iOS

**Dono:** Luna, uma fase acoplada por feature; iOS já validado.  
**Arquivos:** somente Android sources/tests/baselines autorizados, mais fixtures
parity quando o diff exigir.

1. Copiar decisão/ordem/semantics observáveis, não layout literal iOS.
2. Usar Material sheets, menus, dialogs, picker e 48dp target.
3. Mapear copy pelo catálogo gerado de `fixtures/product/copy-catalog.json`;
   strings não ficam em Composable.
4. Reproduzir loading, refresh, stale cache, error, retry, offline e race guards.
5. Atualizar `design-system/platforms/android.md` só para substituição nativa
   observável.
6. Gerar screenshot reference apenas após revisão visual; não usar snapshot
   efêmero como requisito essencial.

**Done:** Android passa os mesmos casos de estado, copy, action, ordering,
accessibility e transport que iOS; divergências são somente primitivos nativos
documentados.

## 8. Casos numéricos obrigatórios

| Caso | Setup | Observação esperada |
| --- | --- | --- |
| C01 | 49 UserBooks em 3 páginas, 49 records | all-pages termina sem duplicata/omissão |
| C02 | Book A pessoal página 39/336, Club import baseline 39 | pessoal 39; Club tracked 0; rank/history não usa 39 |
| C03 | C02 avança para 40 | Club tracked 1; detail refetch vê 40/1 conforme projection |
| C04 | pending ClubReading sem record ID | sem progresso pessoal inventado; history não conta active |
| C05 | suspended record em 120 | página Club congela; notes autorizadas preservadas |
| C06 | reread: completed 2024 + paused 2026 | completion filter casa uma vez; status atual paused |
| C07 | completion 2024-02-29 e range local | inclui leap day com `[start,nextDay)` |
| C08 | missing `publishedDate`, missing category | `Unknown` e `Sem gênero informado`; sem data inventada |
| C09 | title “Água”/“agua”, accents/case | sort/filter normaliza matching, display preserva copy |
| C10 | 36 known badges + 1 unknown | known asset; unknown placeholder circular e acessível |
| C11 | JPEG/PNG/GIF/WebP/HEIC/HEIF <=3MB | Club member B cold-loada original se platform suporta |
| C12 | Club image >3.000.000 decoded bytes | rejeita com estado local recuperável, sem upload |
| C13 | avatar EXIF orientations 1–8 + front camera | mesma orientação visual sem double-rotate |
| C14 | `Concluído` em pt, `Finished` em en, narrow/large font | palavra inteira, slot alinhado, 44pt/48dp target |
| C15 | private annotation, Club A, Club B same Book | cada audience isolada; nenhuma publicação automática |
| C16 | page 39 + reaction + comment, retry same ID | uma progress entry e uma annotation |
| C17 | offline after accepted response / before response | GET confirmation quando aceito; retry same ID quando ambíguo |

## 9. Loading, erro, offline, corrida e acessibilidade

| Concern | iOS | Android |
| --- | --- | --- |
| loading inicial | skeleton conforme `screen-matrix`; disable edit até detail | Compose skeleton/state equivalente |
| refresh | last-valid fica visível; indicador sem apagar dados | mesma regra em `ProductUiState` |
| erro recuperável | copy local via `BookclubCopy`, retry inline/toast existente | `ProductCopy`/catalog, retry Material |
| 401 bearer atual | limpar session/projections | mesma invalidação e cancelar requests |
| 403/404/409 | manter draft; sem repostar aceito | manter draft; status sem branch em message |
| offline cache | marcar cached; commands não enfileirados indefinidamente | mesma fronteira; retry deliberado |
| race | generation/session token; response stale ignorada | Job cancel + generation keys |
| hit target | ≥44pt; VoiceOver value/action | ≥48dp; TalkBack role/action |
| Dynamic Type/font scale | labels completos, reflow, sem truncar crítica | font scale ≥1.5, semantics completas |
| Reduce Motion | sem burst/rotate não necessário | respeitar animator duration/system settings |
| privacy | private IDs/text never in public/report request | mesma regra e logs redacted |

## 10. Testes e comandos reais

Os comandos abaixo já existem nas instruções do repositório. Executar dentro do
diretório indicado; não criar aliases ou scripts falsos.

### Raiz

```sh
scripts/contracts/check-bookclub-api.sh
scripts/parity/check-product-parity.sh
git diff --check -- docs/product/2026-09-09-feedback-api-execution-plan.md docs/product/2026-09-09-feedback-apps-execution-plan.md
```

Se `copy-catalog` mudar por copy iOS, regenerar pelo comando existente:

```sh
swift scripts/parity/export-ios-copy.swift \
  app-ios/Bookclub/AppSettings.swift \
  fixtures/product/copy-catalog.json
```

### iOS, de `app-ios/`

```sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'generic/platform=iOS Simulator' \
  CODE_SIGNING_ALLOWED=NO build
```

```sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub \
  -configuration Staging -sdk iphonesimulator \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
```

Para mudanças de transporte/modelo, incluir `BookclubContractTests.swift`; para
paridade visual, `ParityGoldenTests.swift`; para behavior, `BookclubTests.swift`.

### Android, de `app-android/`

```sh
./gradlew lintDebug testDebugUnitTest assembleDebug
```

```sh
./gradlew validateDebugScreenshotTest
```

Com emulator/device disponível:

```sh
./gradlew connectedDebugAndroidTest
```

`./gradlew updateDebugScreenshotTest` só é permitido após revisão visual
intencional. Não usar `assembleStaging`/`bundleStaging`: exigem signing/env e
estão fora do escopo.

### Testes de backend para o contrato

Somente quando API mudar, em `../bookclub-api/`, os scripts existentes são:

```sh
pnpm check
```

O script executa lint, typecheck, openapi check e Vitest. Testes focados existentes
podem ser chamados com `pnpm test -- tests/modules/safety/safety.endpoint.test.ts`
ou o caminho equivalente já presente; novos nomes só entram no comando depois de
o arquivo existir. Não usar produção nem dados pessoais.

## 11. Inventário de screenshots e fixtures

Esses nomes documentam estados revisáveis; contrato e testes continuam essenciais.

| Estado | Caminho |
| --- | --- |
| Feedback EN/light | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/ReadingFeedbackEnglishLightPreview_reading-feedback-en-light_f1ce652f_0.png` |
| Feedback PT/large | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/ReadingFeedbackPortugueseLargeTextPreview_reading-feedback-pt-large-text_6ae504ff_0.png` |
| Library EN/light | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/LibraryAllEnglishLightPreview_library-all-en-light_66ed6c3f_0.png` |
| Library PT/large | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/LibraryAllPortugueseLargeTextPreview_library-all-pt-large-text_9841cd82_0.png` |
| Account PT/dark | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/AccountPortugueseDarkPreview_account-pt-dark_882eb063_0.png` |
| Badges known detail | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesDetailPortugueseLightPreview_badges-detail-pt-light_fd734e52_0.png` |
| Badges unknown/zero | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesZeroEarnedPortugueseLightPreview_badges-zero-earned-pt-light_9d6b2f99_0.png` |
| Badge large/dark | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/BadgesDetailPortugueseLargeTextDarkPreview_badges-detail-large-text-dark_54c596d1_0.png` |
| Club restriction | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/RestrictedClubDetailPreview_club-restricted-pt-dark_4fac3ebe_0.png` |
| Club spacing large | `app-android/app/src/screenshotTestDebug/reference/com/bookclub/app/ParityScreenshotPreviewsKt/ClubDetailSpacingPreview_club-detail-spacing-pt-large_9c7e0700_0.png` |

Antes de uma revisão visual, confirmar o arquivo com:

```sh
rg --files app-android/app/src/screenshotTestDebug/reference | rg 'ClubDetailSpacing'
```

Screenshots continuam evidência visual auxiliar; não substituem contrato, teste ou prova de build.

## 12. Worker protocol obrigatório

Este protocolo é autocontido para qualquer worker que receba este plano.

1. Astra coordena, decide escopo/arquitetura e faz revisão/avaliação final.
2. Luna implementa, edita e testa com `gpt-5.6-luna`; `xhigh` é padrão e `max`
   vale para a fase mais difícil; nunca escolher `low` ou `medium`.
3. Worker começa em fork fresco com `fork_turns="none"`, recebendo fase,
   arquivos próprios, dependências/gates, fontes obrigatórias e critérios.
4. Um worker assume uma fase acoplada. Paralelizar só branches independentes com
   benefício claro; não delegar recursivamente.
5. Worker lê o documento inteiro, regras atuais e símbolos afetados antes de editar.
6. Worker testa o lote inteiro, entrega uma vez e não entra em ciclo de perguntas,
   status ou revisão.
7. Astra inspeciona diff/evidência reais no encerramento; claim não é aceite sem
   comando, exit code e observável.
8. Se incompleto, preservar arquivos/evidência e parar/encerrar o worker quando a
   ferramenta permitir; não alegar hard delete de contexto sem suporte.
9. Correções vão para worker novo, fresco, com bounded fixlist; não mandar revisão
   a worker encerrado nem reutilizar contexto velho completo. Com este toolset,
   usar interrupt/stop quando disponível e nunca afirmar hard deletion de contexto
   quando a ferramenta não suportar isso.
10. Segredo, produção, assinatura e ação destrutiva continuam boundaries de
    autoridade; concluir somente trabalho independente.

### Handoff pronto para copiar

```md
Worker: Luna / gpt-5.6-luna / xhigh ou max
Fork: fresco; fork_turns=none
Fase: APP-__ até APP-__
Arquivos de escrita: ...
Arquivos de leitura: ...
Gate API: snapshot/hash/operation IDs ...
Gate visual: tokens/baseline ...
Implementação observável: ...
Comando — exit code — saída: ...
Casos C01–C17 cobertos: ...
F01–F13: status individual
Diff e símbolos: ...
Pendência exata: ...
Próximo worker/handoff: ...
```

## 13. Critérios de aceite por ID

| ID | `Done` checkável |
| --- | --- |
| F01 | criação/reuso 200/201, mesma edição, abertura pessoal e sem início implícito |
| F02 | nota própria hidrata; legacy private; structured public only when explicit |
| F03 | 39/336 pessoal, baseline Club e tracked 0→1 comprovados; sem cálculo cliente |
| F04 | default private, um Club por publicação, cross-Club isolado, author-only edit |
| F05 | page/reaction/comment atômicos, page-only preservado, retry sem duplicata |
| F06 | EXIF 1–8/front-camera correto, server-first install, falha preserva avatar |
| F07 | crop/zoom/rotate preview/cancel/save; Club original intacto sem edição |
| F08 | membro B cold load, replace/remove/retry e tipos suportados; causa localizada |
| F09 | 36 known mapeados, unknown acessível, award não inferido pelo cliente |
| F10 | 49+ records, all-pages, sort/filter/date/genre/count/reset e reread correto |
| F11 | `Concluído`/`Finished` inteiro em narrow/large/grid/list |
| F12 | estados positivos legíveis e tokens alinhados em dark iOS/Android |
| F13 | paused preserva página/history/notes/rating e resume autorizado |

Cada linha só é `Done` com evidência de comportamento; screenshot sozinho não
fecha uma linha.

## 14. Auditoria final e status

Antes do handoff, marcar:

- [ ] Apenas arquivos autorizados foram alterados.
- [ ] iOS behavior foi validado antes do Android parity.
- [ ] OpenAPI atual foi usado; rota proposta não foi chamada antes de pinagem.
- [ ] Store/cache/sessão têm geração e race fence.
- [ ] Refresh ocorre em entrada, resume, pull e após mutação relacionada.
- [ ] Legacy notes não foram inferidas, duplicadas ou apagadas.
- [ ] Private/public Club audience não vaza entre Clubs.
- [ ] Page é absoluta e baseline não é calculado pelo cliente.
- [ ] Loading, last-valid, retry, 401, 403, 404, 409, offline e cancellation têm estado.
- [ ] EXIF 1–8, crop/zoom/rotate, 3 MB, bytes/MIME e cache foram testados.
- [ ] 36 badges, unknown, build map e fallback foram verificados.
- [ ] `Concluído`, pt/en, narrow/large, grid/list e hit targets foram verificados.
- [ ] Dark mode e paused reading continuam positivos.
- [ ] Praise virou regressão e não foi apagado por baseline stale.
- [ ] iOS build/test, Android lint/unit/screenshot e parity têm exit codes.
- [ ] Sem deploy, signing, credenciais, tokens ou usuário real.

Para cada F-ID, usar um status único: `fixed`, `added`, `verified-nochange`,
`inconclusive` ou `blocked`.

```md
F10 — fixed
Arquivos/símbolos: ...
Comando — exit code: ...
Evidência observável: ...
Screenshot/reference (se houver): ...
Risco/pêndencia: ...
Handoff: ...
```

`inconclusive` exige explicar qual caso live/build não foi provado. `blocked`
exige causa exata e dependência externa. Não marcar tarefa ou plano completo se
qualquer item obrigatório ainda estiver aberto.
