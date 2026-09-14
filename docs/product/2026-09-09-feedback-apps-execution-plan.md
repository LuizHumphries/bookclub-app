# Plano de execução de feedback — apps iOS e Android

Data do evento: 2026-09-09
Escopo: plano de execução para os dois apps nativos; esta rodada altera somente
documentação. O plano de API é
[2026-09-09-feedback-api-execution-plan.md](2026-09-09-feedback-api-execution-plan.md).

## 1. Missão, raízes e autoridade

O iOS define comportamento visível, copy, layout, navegação, estado e persistência.
Android reproduz a mesma experiência com primitivos nativos. Um worker deve ler,
antes de mudar comportamento:

- /Users/lgfrota/Projects/Personal/bookclub-app/AGENTS.md;
- as seções acionadas de /Users/lgfrota/Projects/Personal/bookclub-app/CONTEXT.md;
- /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/AGENTS.md e /Users/lgfrota/Projects/Personal/bookclub-app/app-android/AGENTS.md;
- /Users/lgfrota/Projects/Personal/bookclub-app/docs/product/README.md e docs/product/screen-matrix.md;
- /Users/lgfrota/Projects/Personal/bookclub-app/design-system/design-tokens.json;
- implementação/testes atuais em app-ios/Bookclub/, app-ios/BookclubTests/ e app-android/;
- /Users/lgfrota/Projects/Personal/bookclub-app/contracts/bookclub-api-v1.openapi.json.

A raiz do app é /Users/lgfrota/Projects/Personal/bookclub-app. A raiz backend
irmã é /Users/lgfrota/Projects/Personal/bookclub-api; ela é somente fonte de
investigação para este plano. Um worker backend precisa também ler
/Users/lgfrota/Projects/Personal/bookclub-api/AGENTS.md e
/Users/lgfrota/Projects/Personal/bookclub-api/.agents/rules/code-construction.md;
regras backend não são presumidas iguais às dos apps.

Não há deploy, assinatura, credencial, token real, push, WebSocket, serviço novo
de imagem ou migração destrutiva nesta execução. Um snapshot ou arquivo local não
prova o runtime instalado.

O baseline observado é o código, os fixtures e os quatro anexos listados na
seção 11. Runtime instalado, conta, build e estado remoto permanecem desconhecidos
até uma reprodução verificável. Somente dark mode e paused foram elogiados pelo
usuário; acessibilidade, navegação e estados vazios são requisitos de engenharia
e regressão, sem atribuí-los ao relato.

### 1.1 Regra para mudanças futuras

Uma mudança de produto futura atualiza, no mesmo change, as seções relevantes de
`/Users/lgfrota/Projects/Personal/bookclub-app/CONTEXT.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/docs/product/screen-matrix.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/fixtures/product/behavior-scenarios.json`,
os arquivos afetados em
`/Users/lgfrota/Projects/Personal/bookclub-app/fixtures/product/`, e os docs
afetados de `/Users/lgfrota/Projects/Personal/bookclub-app/design-system/README.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/foundations.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/components.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/platforms/ios.md` e
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/platforms/android.md`.
Cada tarefa mantém Done, dependências e pointers de fonte, sem abrir um novo
workflow completo. Copy nova entra em BookclubCopy pt/en em
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AppSettings.swift`;
regenere `/Users/lgfrota/Projects/Personal/bookclub-app/fixtures/product/copy-catalog.json`
com `/Users/lgfrota/Projects/Personal/bookclub-app/scripts/parity/export-ios-copy.swift`.
Android consome o catálogo gerado em
`/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/copy/ProductCopy.kt`.
Tokens visuais só mudam em
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/design-tokens.json`
e nos espelhos
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookclubTheme.swift`
e
`/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt`; layout puro
não altera tokens. Novo Swift em
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/` também entra no arquivo
hand-authored `/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub.xcodeproj/project.pbxproj`.

## 2. Contrato e sequência sem ciclo

O commit 1bfc4be5435ee9ffc248fdccaa9eb94452805060 é BASELINE somente. O pin
6b2581332435a197453d509623d9636bad0f7c19 é stale. O worker de API implementa
backend, migração e OpenAPI gerado. O worker de integração/apps sincroniza a nova
referência e adapta os clients. Só use uma nova referência aprovada de 40
caracteres hexadecimais contendo o artefato gerado. Não invente ref, sync dirty,
deploy ou conclusão remota.

A sequência é:

1. Baseline e diagnósticos existentes podem começar imediatamente: add-from-Club, hidratação, F03, imagem, badges, filtros, labels, dark mode, paused e editor.
2. Worker API implementa schema/CRUD, progresso atômico, compatibilidade e safety, com testes.
3. Worker API gera OpenAPI e entrega artefato local.
4. Após commit/ref novo, aprovado e full 40 hex, worker apps sincroniza o contrato e adapta models/transport.
5. iOS valida primeiro; Android porta a decisão e valida paridade.
6. G5 é revisão final do projeto; nunca é pré-requisito para backend handoff.

Glossário de gates (igual ao plano API): B0 = baseline e diagnósticos
independentes; B1 = backend schema/CRUD, progresso atômico, compatibilidade,
safety e testes; B2 = OpenAPI gerado e artefato local validado; B3 = referência
nova aprovada de 40 hex e sincronização; B4 = iOS transport/UI e testes; B5 =
paridade Android e testes finais. G5 é revisão do projeto e não substitui
B1–B5.

APP-06 (diagnóstico de imagem) não depende do novo API-05. A hidratação cold de
APP-01 não depende de annotations novas. API-06 de ranking/history também não é
gate de progress. Sem ref aprovada, complete as correções locais e reporte o
gate de integração como blocked.

No gate B3, use somente uma referência backend aprovada full 40 hex, com
checkout limpo e `openapi/v1/openapi.json` gerado no commit:

~~~sh
cd /Users/lgfrota/Projects/Personal/bookclub-app
BOOKCLUB_FEEDBACK_APPROVED_SHA="<SHA_FULL_40_HEX_FORNECIDO>"
test "$BOOKCLUB_FEEDBACK_APPROVED_SHA" != "<SHA_FULL_40_HEX_FORNECIDO>"
test "$(printf '%s' "$BOOKCLUB_FEEDBACK_APPROVED_SHA" | grep -E '^[0-9a-f]{40}$')" = "$BOOKCLUB_FEEDBACK_APPROVED_SHA"
test -z "$(git -C ../bookclub-api status --porcelain)"
scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision "$BOOKCLUB_FEEDBACK_APPROVED_SHA"
scripts/contracts/check-bookclub-api.sh
~~~

Substitua o placeholder somente pelo SHA fornecido; não use baseline/pin stale e
não faça deploy/push automático. Se o SHA aprovado faltar, o backend local pode
ser entregue com código, testes e artefato gerado prontos; apenas a sincronização
dos apps fica blocked.

## 3. Rastreabilidade F01–F14

| ID | Resultado | iOS | Android | Dependência |
| --- | --- | --- | --- | --- |
| F01 | Adicionar título do Club ao acervo | /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift, /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift, /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift | app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt, app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt, app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt | existing createUserBook; método Android addUserBook |
| F02 | Notas de outros membros ausentes na visão compartilhada | /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift, /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubVaultView.swift, /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift | /Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/PersonalBookScreen.kt, /Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt | hidratação legacy de notas próprias é side finding; nova API após sync |
| F03 | Pessoal 39/336 versus Club baseline | /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift, /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift | app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt, app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt | servidor e lifecycle |
| F04 | todos os Clubs, privado ou Clubes escolhidos | editor de audience em /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift e /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubVaultView.swift | /Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/PersonalBookScreen.kt e /Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt | contrato aprovado; `all_clubs` dinâmico ou uma annotation com vários ClubBooks |
| F05 | page + reaction + comment | app-ios/Bookclub/UserBookView.swift, app-ios/Bookclub/UserBookService.swift | app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt, app-android/app/src/main/java/com/bookclub/app/ui/PersonalBookScreen.kt | progress atomic |
| F06 | avatar EXIF e payload | app-ios/Bookclub/AppSettings.swift, app-ios/Bookclub/AccountTabView.swift | app-android/app/src/main/java/com/bookclub/app/core/settings/ProfileImageStore.kt, app-android/app/src/main/java/com/bookclub/app/ui/AccountScreen.kt | sem API nova |
| F07 | crop/zoom/rotate | picker/editor nativo iOS | picker/editor nativo Android | sem serviço novo |
| F08 | imagem do Club | ClubContractService.clubImage em app-ios/Bookclub/ClubContractTransport.swift perto de 746; hidratação em app-ios/Bookclub/ClubsView.swift | ProductRepository.getClubImage em app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt perto de 230; app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt | diagnóstico independente |
| F09 | catálogo de badges | app-ios/Bookclub/BadgesView.swift, catálogo existente | app-android/app/src/test/java/com/bookclub/app/ui/BadgeArtworkResourceTest.kt, app-android/app/src/main/java/com/bookclub/app/ui/BadgesScreen.kt | IDs server-authoritative |
| F10 | sort/filter local | /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift, /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift, /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryView.swift | app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt, app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt, app-android/app/src/main/java/com/bookclub/app/ui/ReadingScreens.kt | all pages |
| F11 | label Concluído | /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryView.swift | app-android/app/src/main/java/com/bookclub/app/ui/ReadingScreens.kt | sem API |
| F12 | dark mode | /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookclubTheme.swift e telas | app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt e telas | sem API |
| F13 | paused reading | /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift, /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift | /Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt, /Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/PersonalBookScreen.kt | preserve lifecycle |
| F14 | Seção de anotações do Club sem “Vault/cofre” para leitores | /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AppSettings.swift:clubVaultTitle, /Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubVaultView.swift | /Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt | APP-17 é copy-only e independente da API; verified-nochange no contrato |

## 4. Estado de privacidade

Diferencie no código, copy e relatório:

| Momento | Regra para apps |
| --- | --- |
| Snapshot atual | /shared pode ainda expor notes legacy para mais de um Club. Mostre a audiência real e preserve legacy; esconder CTA não promete privacidade. |
| Alvo local | UI nova pode preparar o modelo private/club com conjunto de ClubBooks somente como proposta até haver testes backend + contrato compatível. Preserve copy da audiência atual e não mostre “Só você” só porque a nota não aparece nesta tela. |
| Cutover verificado | Somente após runtime alvo comprovado: /shared tem notes: [] para todo caller, owner GET/PATCH legacy continuam e a UI nova pode afirmar private. |

Não use snapshot de contrato, cache local ou preview para afirmar deploy. Restrição
de perfil deve mascarar perfil; restrição de UserBook deve mascarar texto e
reação; flags vindas do DTO governam o estado.

## 5. APP-00 — baseline e guardas

Antes de editar:

1. Registrar git status --short e preservar badges, theme, copy, fixtures e baselines paralelos.
2. Conferir scripts/contracts/check-bookclub-api.sh e o parity check existente como baseline; não repetir checks amplos em documentation-only sem novo motivo.
3. Mapear símbolo real antes de citar path; escrever sempre o caminho completo.
4. Registrar os anexos originais e observações textuais da seção 11.
5. Manter o diff do worker separado de alterações preexistentes.

Done: cada F-ID aponta para path completo e símbolo; baseline e qualquer falha têm
exit code e causa; nenhum preview de ReadingFeedback é tratado como foto
relatada.

## 6. Correções independentes

### APP-01 — F02 side finding: hidratação legacy cold e Club refresh

Dono: worker apps. Arquivos iOS
/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookService.swift,
/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift e
/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubVaultView.swift;
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift`
permanece somente routing/service. Android
/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt,
/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/PersonalBookScreen.kt,
/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt.

O relato primário F02 é Notas de outros membros ausentes na visão compartilhada. A
hidratação de notas próprias abaixo é side finding independente. A lista/resumo
pode omitir notes; quando notes estiverem omitidas, a tela de anotações do livro
deve carregar getUserBook antes de renderizar. Loading e erro têm estado
observável, não viram lista vazia; edição fica desabilitada até hidratação
autorizada. Use updatedAt/generation guard para que uma resposta velha não
substitua detalhe atual. Preserve draft em retry.

A projeção legacy compartilhada inclui somente Membership active e leitura
unresolved active ou suspended; pending é zero e suspended congela
tracked pages. Não substitua interval tracking por currentPage - baseline
ingênuo através de pause/resume. Se a nota já aparece no detalhe, registre a
hidratação como side finding separado, não como causa de F02.

Done: cold/warm/error/retry mostram notas próprias com a mesma audiência real e
respostas fora de ordem não regressam estado.

### APP-02 — F01: Add from Club

A tela cobre título/capa já carregados:

- Livro owned abre o UserBook pessoal existente; não faz POST.
- Livro unowned abre preview nativo com CTA Adicionar à biblioteca.
- Somente esse CTA explícito envia POST /v1/user-books, usando source=google_books e externalId reais do item.
- ProductRepository.addUserBook é o método Android correto; não crie ou cite createUserBook como método de repository.
- Aceite respostas 200 replay e 201 create; bloquear clique duplicado e repetir retry ambíguo com o mesmo mutation ID/body.
- Preserve tab Club de origem e back route após preview/add.
- Manual ou item sem external ID fica indisponível com copy honesta. Não faça Google/search por título, não inicie reread, reading record, ClubReading ou rating.

Done: testes cold/warm, owned/unowned, 200/201, duplicate click e failed retry
abrem o mesmo UserBook sem mutação extra.

### APP-03 — F03: geração e invalidação de Club detail

iOS: `/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift`
save, `/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift`
LibraryStore.setPage/apply, e
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubsView.swift`
Club detail.
Android: app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt
updateBookPage/applyReadingRecord/loadClub e
app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt.

Depois de mutação pessoal aceita, invalide apenas Clubs afetados do mesmo Book;
revalide em entrada, resume e pull-to-refresh. Preserve last-valid durante
loading/erro e use generation/session guard; response velha de logout/login não
instala sucesso. O backend permanece a fonte de trackedPages.

Use copy compartilhada em BookclubCopy pt/en que distinga “página pessoal” de
“páginas contadas no Club” e rotule o valor importado como pt “Ponto de partida
no clube” / en “Starting page in this club”.
Depois de aceitar o import, atualize todas as views afetadas (Library, Home,
UserBook e Club detail) por uma invalidação única; nunca corrija o Club 0 usando
o valor pessoal 39.

Fixtures de comportamento: `after_import` pessoal 39/336 => Club 0; `advance`
pessoal 40 => Club 1; `whole_record` baseline Club 0 => Club 39 (verificar a
regra existente antes de codificar); pending sem record => 0; pause congela o
valor; resume conta somente o novo intervalo e não credita tempo retroativo.
Corrida invertida não regride e response velha de logout/login não instala
sucesso. Done: os estados mostram essas labels e números em todas as views
afetadas, com refresh/re-entry/resume e sem derivar a página Club no cliente.

### APP-04 — F06: perfil e EXIF

Em iOS, o símbolo ProfileImageStore é struct em
app-ios/Bookclub/AppSettings.swift; não cite AppSettings.ProfileImageStore.
Em Android use
app-android/app/src/main/java/com/bookclub/app/core/settings/ProfileImageStore.kt
e app-android/app/src/main/java/com/bookclub/app/ui/AccountScreen.kt.

1. Normalize EXIF orientation 1–8 uma vez antes de crop/re-encode; cubra front camera sem mirror duplo.
2. Use fixture assimétrica com letras/canto colorido.
3. updateAccount não tem clientMutationId; não aplique generic domain mutation body a PATCH de auth/profile.
4. Respeite payload server <=2048 caracteres e limite client iOS <=1900 quando aplicável; instale cache só depois de response aceita.
5. Se imagem foi aceita mas refetch falhou, mantenha avatar aceito e marque refresh pendente. Se save falhou, mantenha avatar anterior e draft. Resposta velha não substitui avatar/session atual.

Done: oito orientações, front camera, accepted+refetch-failure, failed save,
cancel e retry são observáveis; nenhum giro duplo.

### APP-05 — F07: editor nativo

Editor opcional oferece Usar original ou Editar.

- Sem edição, Club conserva bytes, MIME e dimensões originais.
- Com edição, preview aprovado é o output enviado.
- Cancel não faz network nem mutação de cache.
- Perfil usa crop/zoom/90° rotation, preview circular e output quadrado.
- Crop usa orientação já normalizada; não normalize novamente.
- Formato não suportado pode manter upload original e mostrar que edição não está disponível; não reescreva formato silenciosamente.
- Não crie serviço de imagem ou permissão nova.

Done: cancel, original, edited preview, save, failed save/retry e formato não
suportado passam nas duas plataformas.

### APP-06 — F08: Club image

Símbolos obrigatórios e reais:

- iOS: ClubContractService.clubImage em app-ios/Bookclub/ClubContractTransport.swift perto de 746; hidratação em app-ios/Bookclub/ClubsView.swift; cache BookclubImageCache em app-ios/Bookclub/BookclubTheme.swift perto de 1686 e ClubImageCache em app-ios/Bookclub/ClubsView.swift perto de 610, conforme o símbolo presente.
- Android: ProductRepository.getClubImage em app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt perto de 230 e telas em app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt; use apenas símbolos confirmados no cache atual.

Teste membro B em cold load autenticado, referências/revision, JPEG/PNG/GIF/WebP/HEIC/HEIF quando suportado, 3.000.000 bytes decodificados e falhas de decode/network/404. Failure mantém title, initials e conteúdo; retry substitui apenas imagem aceita. Replace/remove invalida chave antiga e resposta velha não restaura arte. Se não houver causa reproduzida, reporte inconclusive.

Done: causa localizada em seleção/upload/request/response/auth/decode/cache/render
ou o caso é explicitamente inconclusive.

### APP-07 — F09: badges

Os 36 IDs observados são baseline inspecionado, não hardcode permanente. Compare
catalogue IDs atuais com mapeamento de assets source/generated dinamicamente,
preserve IDs imutáveis e estado server-earned desconhecido. Não compare hash de
assets redimensionados entre plataformas.

iOS: app-ios/Bookclub/BadgesView.swift e catálogo existente. Android:
app-android/app/src/main/java/com/bookclub/app/ui/BadgesScreen.kt e
app-android/app/src/test/java/com/bookclub/app/ui/BadgeArtworkResourceTest.kt.

Fixtures: known earned, known locked, unknown com título legível, zero-earned
(separado de unknown) e 36/36 earned. Unknown usa placeholder circular
acessível sem esconder award real ou pedir URL. Incidente sem ID real/build
permanece inconclusive mesmo se testes de regressão passarem.

Done: known asset, unknown placeholder, catálogo dinâmico e estados earned/locked
têm evidência observável.

### APP-08 — F10: paginação, sort, filtros e datas

Carregue listUserBooks e listReadingRecords até hasNextPage=false, com
limit=100, e teste 201 items em 100/100/1. Erro não vira lista parcial.

Não crie selector de publication-year neste feedback. O sort deve ser explícito:
`latestActivity DESC` é o máximo de `UserBook.updatedAt` e de todos os
`ReadingRecord.updatedAt`; `dateAdded DESC` é `UserBook.createdAt`; `titleAZ` e
`titleZA` usam título normalizado asc/desc.
Todo empate termina em `UserBook.id ASC`, datas ausentes ficam por último, a
comparação de texto é codepoint, locale-independent, com chave
`trim → NFKD → remover combining marks → Unicode casefold → colapsar
whitespace`; display permanece original. Timestamps são comparados como
instantes UTC antes da conversão de calendário local para filtros.

Categorias vêm de `Book.categories`: trim, normalização da mesma chave,
deduplication e uma opção All, um gênero canônico ou Unknown. O label exibido é
o primeiro original trimado na ordem lexicográfica; as opções vêm da biblioteca
completa não filtrada. Status AND gênero AND data devem ser aplicados juntos.

O backend cria registros históricos com `completedAt` igual ao instante de
importação. Esta feature usa o campo existente `UserBook.createdAt` para adição;
não crie `addedAt`, não decodifique `entryMode`/`declaredCompletionDate` e não
alegue que uma data real histórica foi recuperada. Use o status atual do cartão e
o ReadingRecord atualmente selecionado, sem varrer passagens antigas: status
current `completed` usa `selectedRecord.completedAt`; qualquer outro status,
inclusive reread `paused`, usa `UserBook.createdAt`, mesmo que exista completed
anterior.

O seletor de data possui somente modos exclusivos All, Year e Custom range;
selecionar um limpa os demais. Timestamps são instantes RFC3339 convertidos ao
calendário local. Timestamp escolhido ausente permanece em All e fica fora de
Year/range. Year é [Jan 1 local, Jan 1 do próximo ano); range exige start/end e
start<=end, é inclusivo em datas locais e representa `[startDay, endDay+1)`.
Status AND gênero AND data são combinados depois da escolha por livro. `Unknown`
continua disponível somente como gênero sem categoria.

Fixture mínimo com ordens esperadas (a comparação e filtros usam exatamente estes
IDs):

~~~json
{
  "books": [
    {"id": "b1", "title": "Élan", "categories": [" Fantasy ", "fantasy"], "createdAt": "2026-01-01T00:00:00Z", "updatedAt": "2026-09-01T00:00:00Z", "records": [{"id": "r1", "status": "completed", "completedAt": "2024-02-29T12:00:00.000Z", "updatedAt": "2026-09-03T00:00:00Z"}]},
    {"id": "b2", "title": "A book", "categories": ["Fantasy"], "createdAt": "2024-02-29T23:00:00Z", "updatedAt": "2026-09-05T00:00:00Z", "records": [{"id": "r2-old", "status": "completed", "completedAt": "2020-01-01T00:00:00Z", "updatedAt": "2026-01-01T00:00:00Z"}, {"id": "r2", "status": "paused", "completedAt": null, "updatedAt": "2026-09-02T00:00:00Z"}]},
    {"id": "b3", "title": "The book", "categories": [], "createdAt": "2026-03-01T00:00:00Z", "updatedAt": "2026-08-01T00:00:00Z", "records": [{"id": "r3", "status": "completed", "completedAt": null, "updatedAt": "2026-09-04T00:00:00Z"}]}
  ],
  "expected": {
    "latestActivityDesc": ["b2", "b3", "b1"],
    "dateAddedDesc": ["b3", "b1", "b2"],
    "titleAZ": ["b2", "b1", "b3"],
    "titleZA": ["b3", "b1", "b2"],
    "year2024": ["b1", "b2"],
    "range2024-02-29..2024-02-29": ["b1", "b2"],
    "genreUnknown": ["b3"],
    "statusCompletedGenreFantasyYear2024": ["b1"]
  }
}
~~~

A fixture de limite usa timezone `America/Sao_Paulo`: o timestamp escolhido
`2024-03-01T01:00:00Z` corresponde ao calendário local 2024-02-29, então o range
2024-02-29 inclui o livro. Timestamp escolhido ausente fica em All e não entra
em Year/range; `genreUnknown` continua sendo gênero sem categoria. A fixture
prova que completed usa `completedAt`, paused reread usa `UserBook.createdAt` e
completed antigo não é varrido.

Done: 201 items e todos os casos de data/gênero/status têm resultado
determinístico em pt/en, grid/list, narrow/large font, loading/error/retry.
Quando gênero ou data deixa a consulta vazia, a tela usa uma mensagem comum de
nenhum resultado e limpa somente esses filtros; sort e status permanecem. Se o
status já não tiver livros, permanece o empty state específico do status.

### APP-09 — F11: status

iOS `/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryView.swift`;
Android
app-android/app/src/main/java/com/bookclub/app/ui/ReadingScreens.kt.

Renderize Concluído/Finished completo sem sacrificar hit target 44pt iOS ou
48dp Android. Separe largura da label da métrica progress, preserve geometry,
Dynamic Type/font scale e semantics.

Na lista, a métrica de progress continua limitada ao compactStatusMaxWidth de
56pt/dp; a label usa a largura real da linha e pode reflow em acessibilidade.

Done: nenhum card mostra Con, e pt/en narrow/large mantém alinhamento.

### APP-10 — F12: dark mode

iOS `/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookclubTheme.swift`
e telas Home/Library/Clubs/UserBook/Account; Android
app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt e telas
correspondentes. Compare tokens com
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/design-tokens.json`, revise positive reading/finished/paused/
added/saved, contraste, icon e progress. Não hardcode cor ou mudar ordering,
state, hit target ou motion.

Done: parity tokens e estados positivos ficam legíveis em dark iOS/Android.

### APP-11 — F13: paused

iOS `/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/LibraryModels.swift` e `/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/UserBookView.swift`;
Android app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt,
app-android/app/src/main/java/com/bookclub/app/ui/PersonalBookScreen.kt e
app-android/app/src/main/java/com/bookclub/app/ui/ReadingScreens.kt.

Preserve page, notes, rating e history ao pause/resume; resume somente por ação
aceita. Club projection suspensa congela tracked pages. Não substitua interval
tracking por baseline atual. Teste refresh, cold launch, cached offline e
conflito server.

Done: paused não vira completed/abandoned, não progride sem ação aceita e não
perde histórico.

## 7. Novo recurso após contrato aprovado

### APP-12 — models e transport owner

Gate: B3 com OpenAPI gerado, referência aprovada e sincronizada.
iOS: boundary existente em app-ios/Bookclub/UserBookService.swift e views
owner. Android:
app-android/app/src/main/java/com/bookclub/app/core/network/OperationId.kt,
app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt e
app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt.

Adicione models exatamente ao schema: text nullable <=2000, reaction enum,
visibility, `clubBookIds: UUID[]` (sempre presente no owner DTO e nunca null),
pair page/readingRecordId apenas standalone, timestamps e flags públicos. O
owner recebe todos os alvos; o PublicDTO recebe somente o contexto do Club
solicitado, com visibility=club, e nunca audience array, outro ClubBookId ou
outra Membership. Valide o body de saída contra o contrato; preserve a
compatibilidade do decoder com campos adicionais de resposta.
POST/PATCH/DELETE de nova annotation exigem body JSON com `clientMutationId`.
Hidrate getUserBook antes de editar. Loading/error mantém draft.

Retry:
- a resposta aceita instala o ReadingRecord retornado, depois faz GET annotations, porque a resposta de progress deliberadamente não contém annotation;
- accepted mutation + refresh failure faz GET-only;
- response perdida repete o mesmo POST com mesmo ID e body semântico completo; `clubBookIds` é ordenado canonicamente;
- falha de finish depois de progress/note aceitos repete somente finish;
- não reposte progress/note automaticamente;
- página-only continua com composer opcional vazio e salva a página; validação de textarea não pode bloquear página comum.

Done: iOS compila/testa com o contrato pinado, sem private IDs no DTO público e
com estados de retry distintos.

### APP-13 — audience e cross-Club

All clubs é a audiência padrão. O editor mostra label pt “Quem pode ver?” / en
“Who can see this?” e opções pt “Todos os clubes”, “Só você” / “Clubes
selecionados”, en “All clubs”, “Only you” / “Selected clubs”. A opção de Clubs
abre um checklist nativo multiseleção dos ClubBooks elegíveis do mesmo
Book/edição. All clubs é dinâmico para Clubs atuais e futuros elegíveis com a
mesma edição; private é somente do owner. Resumos visíveis são “Só você”, o nome
do Club selecionado ou “{n} clubes”, com os equivalentes “Only you”, selected
Club name e “{n} clubs”. Salvar em modo club fica desabilitado até haver ao menos
um alvo; abrir pelo Club não muda o default All clubs.

“Selecionar todos” / “Select all” apenas expande o conjunto elegível atual e não
inclui automaticamente Clubs futuros. Na criação ou ao adicionar/substituir
alvos, a seleção deve usar Membership ativa, o mesmo Book/edição, Club aberto,
Book disponível e no máximo um ClubBook por Club; o backend é a autoridade e
valida a mutação atomicamente. Alvos antes selecionados que ficaram
indisponíveis continuam visíveis e removíveis; uma remoção pura é sempre
permitida ao owner, mesmo com alvos retidos readonly/blocked, e não deve falhar
só por essa indisponibilidade. Omitir a audiência mantém os alvos atuais;
escolher private com `clubBookIds=[]` retrai todos. Se o backend rejeitar um alvo
novo, preserve draft/seleção e refaça a busca de elegibilidade. Remover A de A+B
revoga somente A. A mesma annotationId/text/reaction/page/snapshot aparece uma
vez em cada Club selecionado, nunca como cópias independentes. Ao editar
text/reaction, todos os alvos finais retidos precisam estar writable; permitir
remover alvo readonly/blocked e editar os restantes writable atomicamente. A
copy informa ao owner que a alteração afeta todos os Clubs restantes.

Club→private é explícito e preserva author/page/history. Club fechado/archived
bloqueia criação e edição public no alvo, mas owner private CRUD e
retract/delete permanecem disponíveis. Membership restriction mascara somente
profile no Club solicitado; UserBook restriction mascara text+reaction em todos
os alvos; usuário banido mascara profile+notes em todos os alvos. Viewer active lê a linha
mascarada e page/snapshot; blocked ou departed recebe 403 somente no alvo
afetado. Report é scoped ao Club solicitado e à Membership existente nesse
alvo, somente para conteúdo público não mascarado realmente visível. Public list
inclui todos os authorized publications, inclusive VIEWER, uma vez por Club;
legacy /shared mantém sua regra de excluir viewer.

Done: dois usuários e dois Clubs demonstram isolamento cold/warm/re-entry,
owner-only edit/delete, a mesma annotation em A+B, private CRUD e a distinção
entre public readonly e private CRUD.

Fixtures obrigatórios: A+B usa uma annotation e duas projeções; selecionar todos
é snapshot da lista elegível atual; entrar em C depois não inscreve a annotation;
remover A mantém B; remover o último alvo vira private; Club fechado/Book
archived permite leitura readonly ao member active e bloqueia create/edit public
nesse alvo; owner ainda faz private edit, retract e delete; blocked A dá 403 só
em A e unblock restaura A somente se ClubBook/Membership ainda forem válidos;
departed/remove e delete de Club/ClubBook removem somente o join afetado;
account/UserBook delete remove referências; ReadingRecord delete mantém
page/snapshot com record null; membership restriction mascara profile,
UserBook restriction mascara text/reaction e banned mascara ambos; report usa
somente a linha estruturada public não mascarada que o viewer viu no Club
solicitado. Um B inválido rejeita A+B atomicamente, sem seleção parcial.

### APP-14 — progress page/reaction/comment

Use página absoluta e campos reaction/text na mesma ação somente quando
recordReadingProgress existir e o contract B3 autorizar. Não aninhe page ou
readingRecordId dentro de annotation. O servidor escolhe
totalPagesSnapshot. Quando não houver ReadingRecord, o fluxo é explícito:

1. `createReadingRecord`;
2. instale o ID aceito na store;
3. `POST progress + annotation` com um novo `clientMutationId` próprio, distinto
   do usado em `createReadingRecord`;
4. instale a APIReadingRecord retornada;
5. `GET annotations` owner para hidratar a anotação.

Falha em createReadingRecord encerra o fluxo sem POST progress/annotation.
Falha em progress preserva o ID aceito e permite retry somente de progress com
o mesmo ID/body; somente o retry desse progress mantém esse ID/body. Progress
aceito seguido de refresh perdido faz GET-only.
Resposta do mesmo POST perdida repete somente esse progress com o mesmo ID/body;
não cria outro record. Concluir após o progresso é uma ação opcional e separada.
Neste plano, finish significa a operação existente `completeReadingRecord`,
`POST /v1/reading-records/{readingRecordId}/complete`; não existe rota `/finish`.
Se executada, finish exige seu próprio `clientMutationId`; retry de
finish mantém esse ID/body e não repete progress/annotation. A resposta de
progress não contém annotation.

Reação é `excited`, `moved`, `surprised`, `confused` ou `sad`. Normalize text
com trim: vazio sem reação falha; com reaction vira null. Visibility começa
`all_clubs` com `clubBookIds=[]`; private também usa `clubBookIds=[]`, e modo
Club envia o conjunto selecionado em `clubBookIds`, em ordem canônica. Page-only
continua válido com composer vazio e não mostra erro por textarea sem texto.

Done: 39/336 com reação/comentário é atômico, retry não duplica, regressão 39 é
permitida, page-only/cancel/offline/401/403/422 têm estados observáveis.

### APP-15 — Club list e refresh

iOS app-ios/Bookclub/ClubsView.swift; Android
app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt,
app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt e
app-android/app/src/main/java/com/bookclub/app/app/SessionViewModel.kt.

Use somente endpoint Club-scoped, pagine page=1/limit=20 até fim, ordene
createdAt DESC/id tie e mantenha last-valid durante refresh. Mostre publicações
do viewer uma vez por Club, flags notesRestricted/profileRestricted, page e
snapshot para viewer active autorizado; nunca coloque private IDs/text em report
ou log. Invalidate toda projeção antiga e nova depois de create/edit/delete,
remoção de alvo, saída, entrada e resume, usando session/generation guards para
que resposta velha não reinstale uma projeção de outra sessão. Uma escrita aceita
seguida de GET com erro mantém rows válidas; response perdida repete o próprio
ID/body semântico, nunca cria uma publicação duplicada.

Done: Club A nunca mostra Club B, A+B é a mesma annotation contextual,
invalidação cobre todos os alvos antigos/novos, erros preservam rows válidas e
saída remove apenas a projeção afetada sem apagar cópia private owner.

### APP-16 — paridade Android

Portar ordem, decisão, copy, semantics, loading, cache, errors, retry e race
guards validados no iOS, usando Material sheets/menus/dialogs, 48dp e catálogo de
copy. Não copiar layout literal. Strings não ficam em Composable. Atualize docs
de token somente se mudança nativa observável exigir.

O período personalizado usa o DateRangePicker/Dialog do Material 3 com locale do
idioma escolhido, tema corrente e ações explícitas Cancelar/Aplicar; não usa
DatePickerDialog do framework para a interação da biblioteca.

Done: Android cobre os mesmos estados, transporte, acessibilidade e casos
numéricos; diferenças são primitivos nativos documentados.

### APP-17 — F14: nome da seção de anotações

Não há mudança de endpoint, screen ID ou type: `ClubVaultView`,
`ClubVaultScreen` e `club.vault` são identificadores técnicos preservados.

Esta tarefa é independente da nova API e altera somente conteúdo leitor-facing.
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AppSettings.swift:clubVaultTitle`
(linha 2335) é a seção de anotações renderizada por
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/ClubVaultView.swift`
(por volta da linha 311) e por
`/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/ClubScreens.kt`
(por volta da linha 2722).
Use “Anotações” em pt e “Notes” em en. Onde for necessária uma referência
genérica à tela, use “Livro do clube” / “Club book” e preserve o header com o
título do livro. `ClubVaultView`, `ClubVaultScreen`, `club.vault` e chaves
técnicas equivalentes podem permanecer como identificadores internos; não os
mostre como Vault/cofre ao leitor.

Preserve estes nomes de chave e valores futuros no catálogo:

| Chave | pt | en |
| --- | --- | --- |
| `clubVaultTitle` | `Anotações` | `Notes` |
| `clubVaultLoading` | `Carregando anotações` | `Loading notes` |
| `clubVaultEmptyTitle` | `Ainda não há anotações compartilhadas` | `No shared notes yet` |

Antes do cutover backend verificado, o body vazio permanece neutro:
“As anotações deste clube aparecem aqui.” / “Notes from this club appear here.”
Depois do cutover, use: “As anotações compartilhadas com este clube aparecem
aqui. Escolha quem pode ver cada nota.” / “Notes shared with this club appear
here. Choose who can see each note.” Não declare no copy atual que notas legacy
privadas já foram garantidas. Em `clubBookInUseBody`, use no futuro: “Este livro
tem histórico de leitura no clube. Arquive-o para preservar o histórico e
impedir novas leituras no clube.” / “This book has reading history in the club.
Archive it to keep the history and prevent new club readings.” Remova termos
técnicos ClubBook/ClubReading dessa copy. `clubVaultOpenHint` pode permanecer se
já estiver claro.

Quando essa copy futura entrar em `BookclubCopy` pt/en, exporte o catálogo com
`/Users/lgfrota/Projects/Personal/bookclub-app/scripts/parity/export-ios-copy.swift`
a partir de `/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AppSettings.swift`,
atualize
`/Users/lgfrota/Projects/Personal/bookclub-app/fixtures/product/copy-catalog.json`
e deixe o Android consumir o gerado. Rode os testes, cenários e baselines
afetados pelo workflow de paridade existente.

Done: F14 cobre title, loading, empty, archive e accessibility em pt/en sem
nenhuma variante visível de Vault/cofre; a linha de API permanece
verified-nochange.

## 8. Segurança e editor de imagens

Política de client:

| Situação | Comportamento |
| --- | --- |
| owner, Club aberto/Book available | pode criar/adicionar em um ou mais Clubs elegíveis do mesmo Book, um por Club; remoção pura é sempre permitida; text/reaction exige alvos finais retidos writable |
| pending/no reading | publicação pode existir; não exigir join de reading |
| completed/suspended/withdrawn com Membership ativa | publicação existente é reportável para Membership active enquanto public authorized |
| blocked | somente a projeção desse Club oculta/403; join retido; owner private mantém e pode retract/delete; unblock restaura o Club se ainda válido |
| departed/remove membership | remove somente o join afetado; os demais permanecem; último alvo vira private com `clubBookIds=[]` |
| Club/ClubBook delete | remove somente o join afetado; os demais permanecem; último alvo vira private com `clubBookIds=[]` |
| Club fechado/Book archived | active members leem public readonly; sem nova/edit public; private CRUD owner e retract/delete seguem disponíveis |
| account/UserBook delete | server cascade de annotations; UI remove referências após resposta autorizada |

Para perfil, o endpoint updateAccount não recebe client mutation ID; use o
payload publicado e os limites. Para Club mutations existentes, preserve os IDs
de mutação atuais. Diferencie accepted image + refetch failure de failed save.
Older responses nunca substituem avatar/session corrente.

## 9. Testes e comandos

Documente comandos na raiz correta. Para implementação, git diff --check deve
cobrir o diff completo do worker (código, testes, generated contract e fixtures),
não somente estes planos. Nesta rodada documentation-only, não repita checks
amplos sem novo motivo.

Raiz app:

~~~sh
cd /Users/lgfrota/Projects/Personal/bookclub-app
scripts/contracts/check-bookclub-api.sh
scripts/parity/check-product-parity.sh
~~~

iOS, dentro de /Users/lgfrota/Projects/Personal/bookclub-app/app-ios:

~~~sh
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Staging -sdk iphonesimulator -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO build
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Staging -sdk iphonesimulator -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
~~~

Inclua BookclubContractTests.swift, paridade e testes de comportamento afetados,
incluindo a escolha de `completedAt` do record selecionado e `UserBook.createdAt`
para status não completed.

Android, dentro de /Users/lgfrota/Projects/Personal/bookclub-app/app-android:

~~~sh
./gradlew lintDebug testDebugUnitTest assembleDebug
./gradlew validateDebugScreenshotTest
~~~

EXIF e editor exigem evidência de teste conectado com
./gradlew connectedDebugAndroidTest. Se não houver device/emulator, o resultado
é blocked com a saída exata; indisponibilidade não é aprovação opcional.
updateDebugScreenshotTest só após revisão visual intencional. Não use comandos
de signing/staging fora do escopo.

Para mudança backend, o worker API roda em
/Users/lgfrota/Projects/Personal/bookclub-api:

~~~sh
pnpm check
~~~

Não invente nome de teste que ainda não exista; liste o caminho quando o arquivo
for criado e o exit code observado.

## 10. Casos numéricos e visuais obrigatórios

| Caso | Evidência |
| --- | --- |
| 201 records em 100/100/1 | no duplicate/omission |
| current completed + imported record | usa `completedAt` do record selecionado, sem alegar data real |
| selected completed sem completedAt | permanece em All; fica fora de Year/range |
| completed + reread paused | completed usa `completedAt`; paused usa `UserBook.createdAt` e ignora completed antigo |
| leap day e timezone | range local correto |
| 39/336, baseline 39, avanço 40 | tracked 0 depois 1 |
| pending/no reading e suspended | não inventar progresso; suspended congela |
| private, Club A+B, Club B | uma annotation; projeção contextual uma vez por Club |
| A only / A+B / none→private | seleção, multiseleção e revogação total corretas |
| remove A de A+B / remove último alvo | B permanece; último alvo vira private |
| blocked A / B unaffected | A fica oculto; B continua visível; unblock restaura A se válido |
| invalid B em A+B | draft e seleção preservados; nenhuma publicação parcial |
| join C depois | C não recebe annotation automaticamente |
| reorder replay / changed set | mesma ordem canônica é replay; conjunto alterado com mesmo ID é 409 |
| readonly content editing | remove alvo fechado e edita restantes; sem remoção, edição bloqueada |
| report isolation | report somente Club solicitado e Membership existente; sem private/outra audiência |
| VIEWER public | aparece uma vez por Club |
| progress response sem annotation | GET owner posterior |
| response lost e refresh failure | retry POST vs GET-only |
| finish failure | retry finish somente |
| oito EXIF + front camera | mesma orientação visual |
| accepted image/refetch fail | avatar aceito não é revertido |
| failed image save | avatar anterior/draft |
| 36 IDs + unknown + zero-earned | catálogo dinâmico e placeholder distinto |
| Concluído/Finished | inteiro em narrow/large |
| cancel/Usar original/Editar | network e bytes corretos |

## 11. Inventário de screenshots e anexos

As quatro imagens originais anexadas pelo usuário devem permanecer no inventário
textual; previews auxiliares do repositório ReadingFeedback não são as fotos
relatadas:

| Anexo original | Observação |
| --- | --- |
| /var/folders/vr/b3nmtv4n4630fqm258c5g8th0000gn/T/codex-clipboard-bc3f2bba-a5e5-46e8-93d8-f8ed26bebf6e.png | notas próprias e outros estados vazios |
| /var/folders/vr/b3nmtv4n4630fqm258c5g8th0000gn/T/codex-clipboard-5f03821f-7bf8-45a2-b262-16b758c655b3.png | biblioteca pessoal 39/336 |
| /var/folders/vr/b3nmtv4n4630fqm258c5g8th0000gn/T/codex-clipboard-72181e2a-a2ba-45fb-9c1f-102227f1691d.png | ranking/history 0 |
| /var/folders/vr/b3nmtv4n4630fqm258c5g8th0000gn/T/codex-clipboard-1409e348-9be7-4608-975a-6f837b69e398.png | Biblioteca em visualização de lista: Concluído truncado para Con |

Os arquivos são efêmeros; as observações são o inventário autocontido. As
referências de screenshot do Android continuam auxiliares baseline e devem ser
validadas por rg --files, sem substituírem os anexos.

## 12. Protocolo de worker e relatório

Abra worker fresco com fork_turns=none, objetivo delimitado, arquivos próprios,
gates e critérios. Um worker cuida de uma fase acoplada; paralelize somente
branches independentes. Leia documento, AGENTS, CONTEXT, contrato e fontes antes
de editar. Entregue uma vez com diff, comandos, exit codes e observáveis.

Depois de uma revisão, abra worker novo somente para gaps acionáveis. Não devolva
a worker encerrado, não faça ciclo de clarificação e não respawn pela mesma
entrada externa ausente. Conclua o trabalho independente e reporte bloqueio
externo de forma compacta.

Para cada F-ID use exatamente fixed, added, verified-nochange,
inconclusive ou blocked, com arquivos, comando, evidência, gate e próximo
handoff. Astra faz revisão final; uma alegação sem teste não encerra a fase.
