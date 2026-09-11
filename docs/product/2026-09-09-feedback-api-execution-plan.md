# Plano de execução de feedback — API

Data do evento: 2026-09-09
Escopo: plano de investigação e implementação do backend e do contrato; esta
rodada altera somente documentação. O plano companheiro é
[2026-09-09-feedback-apps-execution-plan.md](2026-09-09-feedback-apps-execution-plan.md).

## 1. Como executar

Este plano é autocontido para um worker com pouca inferência. Cada tarefa declara
dono, arquivos, dependências, passos e critério Done. O worker deve distinguir
EVIDÊNCIA (observada no código/teste), HIPÓTESE (ainda por reproduzir), ALVO
(comportamento aprovado para mudança) e SEM-ESPECIFICAÇÃO (relato sem passo
reproduzível).

Raízes estáveis:

| Raiz | Caminho absoluto | Uso |
| --- | --- | --- |
| app | /Users/lgfrota/Projects/Personal/bookclub-app | contrato, iOS, Android, docs |
| backend | /Users/lgfrota/Projects/Personal/bookclub-api | fonte de investigação para o autor deste documento; um worker backend delegado pode editar, testar e gerar artefatos nesta raiz antes do commit |

Leia antes de implementar:

- /Users/lgfrota/Projects/Personal/bookclub-app/AGENTS.md, as seções necessárias de CONTEXT.md, docs/product/README.md, docs/product/screen-matrix.md e as instruções de plataforma;
- /Users/lgfrota/Projects/Personal/bookclub-api/AGENTS.md e /Users/lgfrota/Projects/Personal/bookclub-api/.agents/rules/code-construction.md para qualquer worker backend; essas regras não são presumidas iguais às dos apps;
- o OpenAPI versionado em /Users/lgfrota/Projects/Personal/bookclub-app/contracts/bookclub-api-v1.openapi.json;
- o backend irmão: o autor deste documento o lê; o worker backend delegado pode implementar, testar e gerar o OpenAPI antes do commit. O SHA aprovado é exigido somente para sincronizar a integração dos apps.

O iOS em app-ios/Bookclub/ é a autoridade de comportamento visível. Android
reproduz o comportamento com primitivos nativos. Nenhuma tarefa autoriza deploy,
assinatura, credencial, token real, mensagem externa, dado real ou migração
irreversível.

### 1.1 Regra para mudanças futuras

Uma mudança de produto futura atualiza, no mesmo change, as seções relevantes de
`/Users/lgfrota/Projects/Personal/bookclub-app/CONTEXT.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/docs/product/screen-matrix.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/fixtures/product/behavior-scenarios.json`,
`/Users/lgfrota/Projects/Personal/bookclub-app/fixtures/product/`, e os docs
afetados de
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/README.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/foundations.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/components.md`,
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/platforms/ios.md`
e `/Users/lgfrota/Projects/Personal/bookclub-app/design-system/platforms/android.md`.
Cada tarefa deste plano mantém Done, dependências e pointers de fonte; não crie
um novo workflow completo. Para copy nova, altere
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/AppSettings.swift`
em BookclubCopy (pt/en), regenere
`/Users/lgfrota/Projects/Personal/bookclub-app/fixtures/product/copy-catalog.json`
com `/Users/lgfrota/Projects/Personal/bookclub-app/scripts/parity/export-ios-copy.swift`,
e deixe o Android consumir o catálogo gerado em
`/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/core/copy/ProductCopy.kt`.
Para token visual, altere somente
`/Users/lgfrota/Projects/Personal/bookclub-app/design-system/design-tokens.json`
e os espelhos
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/BookclubTheme.swift`
e
`/Users/lgfrota/Projects/Personal/bookclub-app/app-android/app/src/main/java/com/bookclub/app/ui/theme/Theme.kt`, além dos
docs de design afetados; layout puro não altera tokens. Todo novo Swift em
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub/` entra em
`/Users/lgfrota/Projects/Personal/bookclub-app/app-ios/Bookclub.xcodeproj/project.pbxproj`.

## 2. Proveniência e limite do snapshot

O commit 1bfc4be5435ee9ffc248fdccaa9eb94452805060 é somente a BASELINE atual
para comparação. Ele não é um ref para sincronizar mudanças futuras. O SHA-256
observado do contrato é
dd31099f88f754c8e6d1864d66f090f8c8779653fd4aaffc91748f0e984fc875; o pin
6b2581332435a197453d509623d9636bad0f7c19 é histórico e stale. O build instalado
em staging/produção não foi confirmado. Uma cópia local, uma imagem ou um
snapshot não provam o runtime implantado.

Se o contrato mudar, o worker só pode concluir a sincronização com uma nova
referência aprovada, de 40 caracteres hexadecimais, que contenha o artefato
OpenAPI gerado. Registre a referência exata e a saída do script de sync; não
invente branch, commit, sync dirty ou deploy. Se a referência aprovada não
estiver disponível, conclua código local, migração, artefato gerado e testes que
forem possíveis e reporte o gate de integração exato como blocked.

O worktree tem alterações paralelas em badges, copy, theme, baselines e fixtures.
Preserve-as e limite o diff do worker aos arquivos autorizados.

## 3. Cobertura F01–F14

| ID | Relato | Decisão API |
| --- | --- | --- |
| F01 | Adicionar livro do Club ao acervo | Reusar POST /v1/user-books; identidade por source + externalId; nenhum endpoint de busca/capa |
| F02 | Notas de outros membros ausentes na visão compartilhada | Nova anotação estruturada e projeção pública; hidratação cold de notas próprias é side finding independente do app |
| F03 | Pessoal 39/336, ranking/history 0 | Verificar baseline/lifecycle no servidor; não calcular página Club no cliente |
| F04 | Privado versus Club(s) escolhidos | Uma anotação pode publicar para vários ClubBooks elegíveis, com joins por alvo e autorização atômica |
| F05 | Página, reação e comentário | Progresso + anotação na mesma transação quando o ReadingRecord já existe |
| F06 | Avatar lateral | API conserva limite; normalização EXIF é responsabilidade do app |
| F07 | Crop/zoom/rotate | API recebe o resultado aceito; editor é nativo nos apps |
| F08 | Imagem do Club não chega ao membro | Diagnosticar transporte autenticado, limite, cache e render; corrigir API somente com causa reproduzida |
| F09 | Badge aparece como círculo azul | Catálogo/IDs/assets; estado server-authoritative, sem URL nova |
| F10 | Ordenação e filtros da biblioteca | Clientes carregam todas as páginas e aplicam filtros locais determinísticos |
| F11 | Con em vez de Concluído | Correção de copy/layout nos apps, sem campo novo na API |
| F12 | Dark mode positivo | Regressão visual dos apps, sem transporte |
| F13 | Paused reading positivo | Preservar lifecycle e projeções existentes |
| F14 | Seção de anotações do Club | verified-nochange: renome de conteúdo nos apps; nenhuma alteração de API |

O relato Google sem tela, erro, conta, build ou reprodução permanece
SEM-ESPECIFICAÇÃO; não crie endpoint ou diagnóstico para ele. A observação do
usuário elogiou dark mode e paused; acessibilidade, navegação e estado vazio são
requisitos de engenharia e regressão, não elogios observados. Separe sempre o
baseline observado no código ou anexo do runtime instalado, que segue
desconhecido até reprodução verificável.

## 4. DAG de execução e gates

As dependências são deliberadamente acíclicas:

~~~text
B0 baseline/diagnósticos existentes
 ├─ B1 backend schema + CRUD + atomic progress + compatibilidade + safety + testes
 │   └─ B2 gerar OpenAPI e atualizar artefato local
 │       └─ B3 nova referência aprovada de 40 hex + sincronização explícita
 │           └─ B4 iOS transport/UI/tests
 │               └─ B5 Android parity/tests
 └─ D diagnóstico F03/F06/F08/F09 independente de B1
B6 revisão final do projeto (G5), depois de B5; nunca é handoff de backend
~~~

Regras dos gates:

| Gate | Libera | Evidência |
| --- | --- | --- |
| B0 | todos os diagnósticos e trabalho local | status, hashes, baseline e comandos |
| B1 | schema, CRUD, migração, progresso, compatibilidade e safety | testes backend focados |
| B2 | adaptação de contrato | OpenAPI gerado e validado |
| B3 | clientes | commit/ref novo, aprovado, full 40 hex, com artefato gerado |
| B4 | paridade Android | iOS compilado/testado e transport observado |
| B5 | revisão final | iOS + Android + contrato e diff próprio |
| G5 | avaliação final do projeto | Astra revisa; não bloqueia API enquanto apps aguardam contrato |

Glossário de gates (use estes nomes e limites nos dois planos): B0 = baseline e
diagnósticos independentes; B1 = backend schema/CRUD, progresso atômico,
compatibilidade, safety e testes; B2 = OpenAPI gerado e artefato local validado;
B3 = referência nova aprovada de 40 hex e sincronização; B4 = iOS transport/UI e
testes; B5 = paridade Android e testes finais. O gate G5 é revisão do projeto e
não substitui B1–B5.

API-06 é diagnóstico de ranking/history e não depende de API-05. API-08
(verificação de account/avatar) não depende de API-07 (imagem de Club). O
worker de API é dono do backend, migrações e OpenAPI gerado. O worker de
integração/apps é dono de sincronizar a referência aprovada e adaptar clientes.
Não execute uma referência antiga “porque é a baseline”.

## 5. Achados de leitura e datas históricas

`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/reading-records/reading-records.repository.ts:create`
cria registros históricos com `completedAt = NOW`; esse timestamp de importação
é o campo usado por esta regra quando o livro está atualmente completed. O
campo `declaredCompletionDate`, embora possa existir no transporte, não
participa deste filtro e não deve ser tratado como recuperação da data real de
leitura. Não adicione `addedAt`: a adição usa o campo existente
`UserBook.createdAt`.

Para cada livro, use o status atual do cartão/biblioteca e o
`ReadingRecord` atualmente selecionado, sem varrer uma passagem completed antiga:

1. Se o livro está atualmente `completed`, a data escolhida é
   `selectedRecord.completedAt`.
2. Em qualquer outro status, inclusive reread `paused`, a data escolhida é
   `UserBook.createdAt`, mesmo que existam records completed anteriores.
3. Se o timestamp escolhido estiver ausente, o livro permanece em All e fica
   fora de Year/Custom range; não há categoria de data Unknown.
4. Aplique status AND gênero AND data por livro e publique o livro no máximo uma
   vez. A opção `Unknown` continua somente para gênero sem categoria.

Esses timestamps continuam instantes RFC3339 UTC convertidos ao calendário local
selecionado/no dispositivo. A fixture deve cobrir histórico importado com
`completedAt` de importação, paused reread com completed antigo ignorado,
timestamp escolhido ausente, 2024-02-29 e a fronteira UTC no fuso local
`America/Sao_Paulo`. Não decodifique `entryMode` ou `declaredCompletionDate`
para esta feature e não alegue que a data real histórica foi recuperada.

## 6. Filtros e paginação

Clientes solicitam limit=100. Substitua qualquer caso de 49 records por 201
records em três respostas 100/100/1, verificando ausência de duplicata e omissão
antes de filtrar. Se hasNextPage faltar ou uma página falhar, não publique lista
parcial.

O filtro de ano de publicação está FORA DO ESCOPO deste feedback: não crie
seletor. O seletor de data tem somente All, Year e Custom range; “Ano” usa o
timestamp escolhido pela regra acima, não uma conclusão histórica inferida.
Categorias vêm de `Book.categories`; aplique trim, a mesma chave
`NFKD → remover combining marks → Unicode casefold → colapsar whitespace`, e
deduplicate. A chave canônica usa essa normalização; o rótulo é o primeiro
label original trimado na ordem lexicográfica, estável. Gere as opções a partir
da biblioteca completa e não da lista já filtrada. O seletor tem All, um gênero
canônico ou Unknown.

Sort é determinístico: `latestActivity DESC` usa o máximo de
`UserBook.updatedAt` e de todos os `ReadingRecord.updatedAt`; `dateAdded DESC`
usa `UserBook.createdAt`; `titleAZ` compara título normalizado ascendente e
`titleZA` descendente. Todo empate termina em `UserBook.id ASC`, datas ausentes
ficam por último, a comparação de texto é por code points e independente de
locale, timestamps são comparados como instantes UTC, e o texto exibido
permanece original.

O seletor de data tem modos mutuamente exclusivos All, Year e Custom range;
trocar de modo limpa os demais campos. Cada livro usa exatamente um timestamp:
`selectedRecord.completedAt` quando o status atual é completed, ou
`UserBook.createdAt` em qualquer outro status. Timestamp ausente fica em All e
fica fora de Year/Custom range. Os únicos valores DATE-ONLY são start/end do
filtro UI. Year é [1-Jan local, 1-Jan do ano seguinte); range exige start e end,
com start<=end, e é inclusivo em datas locais representado por
`[startDay, endDay+1)`. All não filtra. Status AND gênero AND data são
combinados depois da escolha por livro; paused reread usa `UserBook.createdAt`,
mesmo com record completed anterior.

Fixture mínimo para implementar e revisar a ordem (IDs são literais de fixture):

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
2024-02-29 inclui o livro. Um timestamp escolhido ausente, como em b3, fica em
All e não entra em Year/range; `genreUnknown` continua sendo o filtro de gênero
sem categoria. Nenhum campo `addedAt` novo é permitido.

## 7. Privacidade: estado atual, alvo e cutover

Separe explicitamente três momentos:

| Momento | Regra |
| --- | --- |
| Atual | /shared ainda pode compartilhar notes legacy; descreva a audiência real observada. Esconder um botão local não torna o dado privado. |
| Alvo | Nova publicação tem visibility=private ou visibility=club com um conjunto explícito de ClubBooks elegíveis; só o backend validado pode prometer “Só você”. |
| Cutover | Após deploy/runtime comprovado, /shared retorna notes: [] para todo caller; GET/PATCH legacy owner permanecem e não há migração destrutiva ou metadata inventada. |

Não declare cutover por alterar snapshot ou UI. A UI de publicação e labels de
privacidade só são liberadas junto de testes de privacidade no backend, contrato
compatível e runtime alvo verificado.

## 8. Schema proposto de anotação estruturada

Os nomes abaixo são PROPOSTA até B2/B3. O worker deve gerar schemas completos,
rejeitar campos desconhecidos e registrar as respostas HTTP exatas. Não escolha
“DTO pode omitir ou manter visibility”.

### 8.1 Campos de criação e PATCH

Autentique o usuário antes de qualquer lookup de replay. Toda mutação nova exige
JSON com `clientMutationId`: POST, PATCH e DELETE. A exceção existente de
atualização de account permanece sem esse campo e sem a regra genérica abaixo.
A identidade é `(authenticatedUserId, method, path, resource, clientMutationId)`.
Cada row de idempotência e cada replay ficam sempre scoped ao principal
autenticado: dois usuários com o mesmo `clientMutationId` não podem acessar nem
repetir a operação um do outro. O `full semantic body` (todos os campos de mutação, exceto
`clientMutationId`) é normalizado como o `command`; omissão, `null`, enums,
strings trimadas e a dupla page/record são significativos. Mesmo ID e mesmo
command são replay; mesmo ID e command diferente respondem
`409 IDEMPOTENCY_KEY_REUSED`. Para POST, nova criação responde 201 e replay
200; PATCH responde 200; DELETE responde 204, inclusive o replay depois da
remoção, pois a chave é consultada antes do lookup. DELETE do próprio recurso
com o mesmo ID/body continua 204 mesmo depois de o recurso desaparecer. Uma
nova tentativa lógica usa ID novo.

Teste obrigatório: dois usuários autenticados que enviam o mesmo
`clientMutationId` não acessam nem fazem replay da linha do outro.

| Campo | POST standalone | PATCH | Nullable | Mutável | Rejeição |
| --- | --- | --- | --- | --- | --- |
| text | opcional | opcional | sim; `null` limpa | sim | trim; vazio vira `null` quando reaction existe, senão INVALID_BODY; >2000 falha |
| reaction | opcional | opcional | sim; `null` limpa | sim | somente `excited`, `moved`, `surprised`, `confused`, `sad` |
| visibility | opcional, default `all_clubs` | opcional | não | sim, mudança explícita | somente `all_clubs`, `private` ou `club` |
| clubBookIds | default `[]` em all_clubs/private; UUIDs requeridos em club | omisso mantém; `[]` ao tornar all_clubs/private; array explícito substitui o conjunto inteiro | não; sempre array | sim com validação atômica | em criação/adicionar: vazio em all_clubs/private; UUID duplicado; dois ClubBooks do mesmo Club; alvo novo inexistente, outro Book/edição ou Club não elegível; remoção pura pode reter alvo existente readonly/blocked |
| page | omisso ou inteiro >=0 | não aceito | não | imutável | par obrigatório quando usado; null explícito, não inteiro ou <0 dá 400 INVALID_BODY; > snapshot dá 422 PAGE_COUNT_EXCEEDED |
| readingRecordId | omisso ou UUID | não aceito | não | imutável; SET NULL quando record é apagado | par obrigatório quando usado; null explícito dá 400 INVALID_BODY; foreign/non-owned/mismatched-Book dá 404 NOT_FOUND |
| clientMutationId | UUID obrigatório | UUID obrigatório | não | identidade da operação | body ausente, UUID inválido ou command reutilizado |

Standalone sem page e readingRecordId é válido e devolve ambos como `null`; um
POST all_clubs ou private omite `clubBookIds` ou envia `[]`, e o output sempre devolve `[]`.
Na entrada, page e readingRecordId são opcionais, mas, quando presentes, são
ambos não nulos: page é inteiro `>=0` e `<= totalPagesSnapshot`, e
readingRecordId é UUID. O par deve ser omitido junto ou enviado completo; par
incompleto ou qualquer `null` explícito retorna 400 `INVALID_BODY`, e page acima
do snapshot retorna 422 `PAGE_COUNT_EXCEEDED`. O snapshot vem do ReadingRecord
autorizado. Na saída, page e readingRecordId continuam campos obrigatórios e
nullable, inclusive após o ReadingRecord ser apagado.
O cliente nunca envia nem recalcula o snapshot. `author`, `book`, page,
totalPagesSnapshot, createdAt e updatedAt são server-only/imútaveis para edição;
createdAt não muda e updatedAt avança no servidor em toda edição aceita.
Campos desconhecidos são rejeitados. Em `visibility=club`, `clubBookIds` deve
conter ao menos um UUID do mesmo Book/edição, com no máximo um ClubBook por Club
distinto; UUIDs duplicados ou dois ClubBooks do mesmo Club retornam 400
`INVALID_BODY`. Na criação e para cada alvo novo, o UUID também precisa apontar
para Membership ativa, Club aberto e Book disponível; uma remoção pura pode
manter alvo existente readonly/blocked. `all_clubs` é a audiência dinâmica: a
publicação aparece em Clubs atuais ou futuros elegíveis onde o autor tenha
Membership ativa e o mesmo Book/edição esteja presente. `Selecionar todos` em
`club` continua sendo apenas uma expansão client-side do conjunto elegível atual.

No PATCH, omissão mantém o valor atual e `null` limpa campos nullable; valide o
par final `visibility + clubBookIds` depois da fusão. Um PATCH somente de texto
não exige repetir `clubBookIds`: a audiência omitida mantém os alvos atuais.
`all_clubs` e `private` exigem `clubBookIds=[]`; `club` exige ao menos um ClubBook do mesmo
Book/edição, cada Club distinto. Na criação ou ao adicionar/substituir alvos,
valide cada alvo novo quanto a Membership ativa, Club aberto, Book disponível e
um ClubBook por Club; a transação rejeita o comando inteiro se qualquer alvo
novo for inválido, sem publicação parcial. Uma remoção pura, inclusive
`all_clubs`/`private`+`[]`, é sempre permitida ao owner, mesmo que os alvos retidos estejam
readonly ou blocked, e não deve falhar só porque um alvo existente retido ficou
indisponível. Ao alterar text/reaction, todos os alvos finais retidos devem estar
writable; remover um alvo readonly/blocked e editar os restantes writable é
permitido atomicamente. Um array explícito substitui o conjunto inteiro; para
A+B virar B, o cliente precisa enviar `[B]`.

Na operação de progresso integrada, page e readingRecordId vêm do comando
externo; o objeto `annotation` aninhado contém somente text, reaction,
visibility e clubBookIds, sem page, readingRecordId ou clientMutationId.

### 8.2 DTOs de saída

O OwnerAnnotationDTO pode devolver annotationId, ownerUserBookId,
readingRecordId privado (obrigatório e nullable após delete do record),
visibility, clubBookIds (obrigatório e nunca null), text, reaction, page
(obrigatório e nullable), totalPagesSnapshot (obrigatório e nullable), createdAt
e updatedAt. A anotação continua sendo uma só, owned pelo UserBook; os joins
`(annotationId, clubBookId)` persistem cada alvo com unicidade. A listagem owner
mostra uma anotação com todos os seus alvos, enquanto a listagem pública projeta
a mesma annotationId/text/reaction/page/snapshot uma vez por Club solicitado,
sem duplicar a anotação por Club. As listagens owner e public sempre
usam o envelope `{items, page, limit, hasNextPage}`. Nunca exponha IDs privados
no DTO público.

PublicAnnotationDTO é fixo e explícito:

~~~json
{
  "annotationId": "66666666-6666-4666-8666-666666666666",
  "author": {
    "membershipId": "77777777-7777-4777-8777-777777777777",
    "profile": { "userId": "public-user-id", "displayName": "Leitora B", "image": null }
  },
  "text": "Quero conversar sobre este final.",
  "reaction": "moved",
  "page": 120,
  "totalPagesSnapshot": 336,
  "createdAt": "2026-09-09T22:01:00Z",
  "updatedAt": "2026-09-09T22:01:00Z",
  "visibility": "club",
  "notesRestricted": false,
  "profileRestricted": false
}
~~~

`author.membershipId` é sempre UUID obrigatório. `author.profile` é sempre uma
chave presente, nullable, com `{userId: string opaca, displayName: string,
image: string|null}`. Quando profileRestricted=true, profile=null e o
membershipId permanece. O DTO público não contém userBookId, readingRecordId ou
qualquer ID privado, nem `clubBookIds`, outras audiências ou memberships. O
`membershipId` é resolvido para o ClubBook solicitado, de modo que o mesmo
annotationId possa aparecer com o contexto de cada Club. Quando
notesRestricted=true, text e reaction são null. page e totalPagesSnapshot são
campos presentes, imutáveis e nullable; continuam visíveis na linha mascarada.
O endpoint é Club-scoped e mantém visibility="club".

Listagem pública inclui a mesma annotation uma vez por Club solicitado, todas as
publicações públicas autorizadas, inclusive as do VIEWER; /shared legacy
continua excluindo viewer conforme sua projeção antiga. Listagens owner e public
ordenam por `createdAt DESC,
annotationId ASC`, usam page=1 e limit=20 por padrão, máximo 100, e retornam
literalmente `{items, page, limit, hasNextPage}`. Um viewer bloqueado ou
departed recebe 403 sem campos; um viewer ativo pode receber a linha com
profile/text/reaction mascarados pelas flags.

Campos de saída e lista são fixos:

| DTO/campo | Obrigatório | Nullable | Mutável | Rejeição/exposição |
| --- | --- | --- | --- | --- |
| OwnerAnnotationDTO.annotationId | sim | não | não | UUID; qualquer ID de outra anotação dá NOT_FOUND |
| OwnerAnnotationDTO.ownerUserBookId | sim | não | não | somente endpoint owner; nunca em public DTO |
| OwnerAnnotationDTO.readingRecordId | sim | sim | não | obrigatório e null após delete do record; nunca em public DTO |
| OwnerAnnotationDTO.text/reaction | ao menos um no conjunto | sim | sim | text >2000 ou enum inválido rejeita mutation |
| OwnerAnnotationDTO.visibility/clubBookIds | visibility sim; clubBookIds sempre presentes | nunca null; `[]` em private | visibility sim; um alvo por Club | private implica `[]`; club exige >=1 alvo do mesmo Book; elegibilidade é validada ao criar/adicionar |
| OwnerAnnotationDTO.page/totalPagesSnapshot | sim como campos | sim | não | ambos null ou ambos não nulos; page validada contra snapshot |
| OwnerAnnotationDTO.createdAt/updatedAt | sim | não | server-only | RFC3339; createdAt não muda e updatedAt avança no servidor |
| PublicAnnotationDTO.annotationId | sim | não | não | UUID público da publicação; sem owner/reading IDs |
| PublicAnnotationDTO.author.profile/userId/membershipId | author, membershipId e profile presentes | profile é nullable; membershipId não | não | profileRestricted mascara profile; membershipId é UUID distinto |
| PublicAnnotationDTO.text/reaction | sim como campos do DTO | sim | não | notesRestricted exige ambos null |
| PublicAnnotationDTO.page/totalPagesSnapshot | sim como campos do DTO | sim | não | não derivar de currentPage; visíveis em linha mascarada |
| PublicAnnotationDTO.timestamps/visibility/flags | sim | flags não | não | visibility é sempre club no endpoint Club-scoped; nunca expõe audience array |

| Query/resposta de lista | Obrigatório/default | Nullable | Mutável | Regra |
| --- | --- | --- | --- | --- |
| page | default 1 | não | query | inteiro >=1 |
| limit | default 20, max 100 | não | query | fora do limite dá INVALID_QUERY |
| order | createdAt DESC, annotationId ASC | não | query fixa | não aceitar ordenação arbitrária |
| items | sim | não | server | somente publicações autorizadas, incluindo VIEWER uma vez |
| hasNextPage | sim | não | server | paginação não pode omitir item por erro silencioso |

### 8.3 Rotas alvo (todas PROPOSTA até B2/B3)

| operationId PROPOSTA | Método e caminho | Resposta | Regra |
| --- | --- | --- | --- |
| createUserBookAnnotation | POST /v1/user-books/{userBookId}/annotations | 201 nova, 200 replay idêntico | owner; standalone sem pair ou com pair page/record do mesmo Book |
| listUserBookAnnotations | GET /v1/user-books/{userBookId}/annotations | 200 | owner; envelope fixo, inclui private e publicações do owner |
| updateUserBookAnnotation | PATCH /v1/user-books/{userBookId}/annotations/{annotationId} | 200 | owner; omisso mantém, null limpa; valida par final |
| deleteUserBookAnnotation | DELETE /v1/user-books/{userBookId}/annotations/{annotationId} | 204, sem JSON | body JSON obrigatório; idempotency antes do lookup; remove annotation e todos os joins |
| listClubBookAnnotations | GET /v1/clubs/{clubId}/club-books/{clubBookId}/annotations | 200 | Membership autorizada; ClubBook do mesmo Club/Book |
| (existente) | POST /v1/reading-records/{readingRecordId}/progress | 200 | page e annotation atomicamente; resposta APIReadingRecord sem annotation |

`clubBookIds` e a audiência são validados na mesma transação. `private` exige
`clubBookIds=[]`; `club` exige ao menos um ClubBook do mesmo Book/edição e um
alvo por Club. Em CREATE e na adição/substituição de alvos, cada alvo novo deve
ter Membership ativa, Club aberto e Book disponível; qualquer falha rejeita o
comando inteiro e não publica parcialmente. Uma remoção pura é sempre permitida
ao owner, inclusive para `private`+`[]`, sem revalidar como writable os alvos
retidos readonly/blocked; audiência omitida mantém os alvos atuais. Uma edição
de text/reaction exige todos os alvos finais retidos writable, mas pode remover
o alvo readonly/blocked e editar os restantes writable atomicamente. O DELETE
não tem resposta JSON. O `clubBookId` escalar permanece válido no path de
ClubBook e no target de report; somente o input da annotation e o
OwnerAnnotationDTO usam `clubBookIds`.

Exemplos completos e sintaticamente válidos (UUIDs são fixtures; o snapshot é
sempre resposta do servidor):

Standalone private, sem página/record:

~~~json
{
  "clientMutationId": "88888888-8888-4888-8888-888888888888",
  "text": "Anotar depois.",
  "reaction": null,
  "visibility": "private",
  "clubBookIds": []
}
~~~

Standalone Club, com record aceito do owner, página válida e dois ClubBooks:

~~~json
{
  "clientMutationId": "99999999-9999-4999-8999-999999999999",
  "text": "Quero discutir este capítulo.",
  "reaction": "moved",
  "visibility": "club",
  "clubBookIds": [
    "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
    "abababab-abab-4aba-8aba-abababababab"
  ],
  "page": 120,
  "readingRecordId": "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"
}
~~~

Progress integrado (o nested annotation não repete page, record ou ID):

~~~json
{
  "clientMutationId": "cccccccc-cccc-4ccc-8ccc-cccccccccccc",
  "page": 121,
  "annotation": {
    "text": "A virada funcionou.",
    "reaction": "surprised",
    "visibility": "club",
    "clubBookIds": [
      "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
      "abababab-abab-4aba-8aba-abababababab"
    ]
  }
}
~~~

PATCH que retrai para private, mantendo uma reação e removendo todos os alvos:

~~~json
{
  "clientMutationId": "dddddddd-dddd-4ddd-8ddd-dddddddddddd",
  "text": null,
  "reaction": "moved",
  "visibility": "private",
  "clubBookIds": []
}
~~~

PATCH que substitui a audiência A+B por somente B:

~~~json
{
  "clientMutationId": "fefefefe-fefe-4fef-8fef-fefefefefefe",
  "visibility": "club",
  "clubBookIds": ["abababab-abab-4aba-8aba-abababababab"]
}
~~~

DELETE também recebe JSON e responde 204 sem body:

~~~json
{
  "clientMutationId": "eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee"
}
~~~

No DELETE, replay do mesmo ID/body retorna 204 mesmo depois da remoção; um
body diferente retorna 409 antes de verificar se a anotação ainda existe.

## 9. Progresso, retry e compatibilidade

recordReadingProgress mantém page-only. Quando houver annotation, o comando
externo fornece a página e o record; o objeto aninhado contém apenas
text/reaction/visibility/clubBookIds. A transação grava ProgressEntry, a
Annotation e todos os joins juntos. Ela não cria um ReadingRecord ausente:
criação anterior e progresso são operações distintas; se a etapa posterior
falhar, conserve o novo record ID aceito.

O mesmo clientMutationId só é replay idempotente com o command normalizado
completo: página, todo o objeto annotation (texto, reação, visibility,
`clubBookIds` ordenados em ordem canônica), demais campos e distinção entre
omisso e null; essa forma canônica alimenta o hash de idempotência. Reordenar o
mesmo conjunto com o mesmo ID/body semântico é replay; alterar o conjunto com o
mesmo ID responde 409 `IDEMPOTENCY_KEY_REUSED`. O ID
não é uma chave apenas de página. Para uma anotação standalone, o servidor aplica a
mesma regra de POST/PATCH/DELETE da seção 8 e grava a resposta de replay. Se
progress + nota forem aceitos mas refresh falhar, faça GET de confirmação; não
reposte a mutação. Se a resposta da mutação se perder antes de saber se foi
aceita, repita o mesmo POST com o mesmo ID e body. Se finish falhar depois de
progress + note aceitos, repita somente finish. Concluir após o progresso é uma
ação opcional e separada. Neste plano, finish significa a operação existente
`completeReadingRecord`, `POST /v1/reading-records/{readingRecordId}/complete`; não existe rota `/finish`. Se executada, finish exige seu próprio
`clientMutationId`; retry de finish mantém esse ID/body e não repete
progress/annotation.

A resposta do progresso deliberadamente permanece no shape atual e não contém a
anotação. O app instala o ReadingRecord retornado e então faz GET de annotations.
Isso elimina a alegação incorreta de que instalar o ReadingRecord também instala
uma anotação.

O array UserBook.notes legacy permanece legível e gravável por clientes
instalados, sem inferir página, timestamp, reação ou audience. Antes do cutover,
/shared conserva a audiência real atual. Depois do cutover, /shared devolve
notes: [] para todo caller; owner GET/PATCH legacy continuam. Não migre nem
apague metadata histórica automaticamente. A UI deve preservar private e seu
CRUD owner até o cutover backend verificado; nunca declarar privacidade falsa
porque uma projeção local escondeu a nota.

## 10. Regras de segurança e ciclo de vida

Novas publicações podem existir sem ClubReading ativo. Safety deve obter o alvo
a partir da publicação autorizada, e não de um join com reading ativo.
`shared_note` continua com alvo Club/ClubBook/Membership. Atualize o arquivo
existente `/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/safety/safety.repository.ts`
no símbolo `captureTarget` para coletar somente text/reaction não mascarados de
publicações estruturadas que o viewer realmente pode ver; nunca capture
legacy ou owner-private notes, nem faça join com ReadingRecord ativo.

| Estado | Criar public | Ler public | Editar/retrair pelo owner | Excluir pelo owner |
| --- | --- | --- | --- | --- |
| owner, Club aberto, ClubBook disponível, Membership active | sim para cada alvo elegível | sim | texto/reaction se todos os alvos retidos forem editáveis; pode remover alvos e editar os restantes atomically | sim |
| owner sem ClubReading active, inclusive pending | sim | sim | mesma regra de todos os alvos retidos | sim |
| ReadingRecord completed/paused ou ClubReading suspended/withdrawn, Membership active | publicação existente segue autorizada; não exigir reading ativo | sim para cada Membership active autorizada | mesma regra de todos os alvos retidos | sim |
| Club fechado ou Book archived | nova publicação nesse alvo não | membros active leem alvo existente readonly | remove/retract permitido; texto/reaction só após remover alvos readonly na mesma mutação, se os restantes forem editáveis | sim, inclusive public e private |
| Membership blocked | não nesse alvo | somente a projeção desse alvo fica oculta/403; joins são retidos | endpoint private do owner mantém conteúdo; owner pode retrair/delete se autenticação existir | sim |
| Membership departed/removed | não nesse alvo | remove somente o join desse alvo; outros Clubs continuam lendo | se for o último join, visibility vira private e a cópia owner permanece | sim |
| Club ou ClubBook deleted | não nesse alvo | remove somente o join afetado; outros Clubs permanecem públicos | se for o último join, visibility vira private e a cópia owner permanece | sim |
| UserBook/account deleted | não | não | não | cascade autorizado da anotação e todos os joins |

Private CRUD é sempre autorizado ao owner do UserBook, sem depender do estado do
Club ou ClubBook; somente uma autenticação negada remove esse acesso. Em
Membership blocked, não altere automaticamente a audiência: o join permanece,
somente a projeção daquele Club fica oculta; no unblock ela volta se ainda
estiver válida. Leave/removeMembership/delete de Club/ClubBook remove somente o
join afetado; se for o último, a transação torna a publicação `private` e deixa
`clubBookIds=[]`, retendo a cópia owner. Remoções e retractions são sempre
permitidas ao owner, mesmo quando um alvo está readonly. Edição de text/reaction
exige que todos os alvos retidos estejam writable; o owner pode remover o alvo
fechado e editar os restantes writable no mesmo PATCH. Delete de UserBook ou
account faz cascade da annotation e dos joins; delete de ReadingRecord faz ON
DELETE SET NULL em readingRecordId, preservando page e totalPagesSnapshot.

| Audience/ator | Criar | Ler | Editar | Unpublish/delete |
| --- | --- | --- | --- | --- |
| private / owner | sim, UserBook próprio | sim, sempre que autenticado | sim; omitted mantém e null limpa | sim |
| private / non-owner | não | NOT_FOUND, sem fields | não | não |
| club / owner, Club aberto e Membership active | sim em um ou mais ClubBooks distintos do mesmo Book; alvo novo exige Membership active, Club aberto e Book disponível | sim em cada alvo autorizado | text/reaction só se todos os alvos finais retidos forem writable; remoção pura sempre permitida; pode substituir o conjunto | sim |
| club / non-owner, Membership active | não | todas as publicações autorizadas, inclusive VIEWER uma vez | não | não |
| club / owner blocked/departed | não nesse alvo | private endpoint do owner retém a cópia; outras projeções seguem | retract/delete conforme autenticação; remoção de alvo bloqueado/departed permitida | sim |
| club / non-owner blocked/departed | não | somente o alvo bloqueado/departed retorna 403 sem fields; outros alvos seguem | não | não |
| club / non-owner com restriction | não | linha do Club solicitado pode ser lida; flags mascaram conforme restriction, sem outras audiências | não | não |
| private ou club / Club fechado ou Book archived | private CRUD do owner continua; nova public bloqueada | active members leem public readonly | somente owner private CRUD e retract; public edit bloqueado | owner pode retract/delete |

Membership restriction mascara somente o profile no Club solicitado. UserBook
restriction mascara text e reaction em todas as projeções da anotação. Banned
user mascara profile e notes públicos em todos os alvos. Um viewer active continua podendo ler a
linha do Club solicitado e page/snapshot mesmo mascarado; o PublicDTO nunca
vaza outras audiências, ClubBookIds ou memberships. Nunca remova silenciosamente
a linha quando notesRestricted/profileRestricted é a resposta autorizada. O
report é scoped somente ao Club solicitado, exige Membership existente nesse
alvo e aceita a projeção pública não mascarada que estava visível ao autor; nunca
captura conteúdo private ou de outros Clubs.

Testes mínimos devem cobrir cada ramo: private CRUD com Club aberto, fechado e
deleted; public create/edit no Club aberto e rejeição no fechado/archived;
leitura active de publicação existente fechada; blocked de A sem esconder B e
unblock de A; departed/remove/delete de Club/ClubBook removendo somente o join
afetado e tornando private apenas quando for o último; edição de text/reaction
rejeitada se algum alvo retido estiver readonly, mas aceita ao remover esse alvo
no mesmo PATCH; owner private após cada transição; UserBook/account cascade;
ReadingRecord delete com SET NULL e snapshots; profile-only, notes+reaction e
profile+notes masking; VIEWER incluído uma vez por Club; report visível não
mascarado, scoped ao Club solicitado, sem active RR join e sem legacy/private.

## 11. HTTP e erros existentes

Antes de codificar, leia /Users/lgfrota/Projects/Personal/bookclub-api/src/shared/errors/http-errors.ts,
/Users/lgfrota/Projects/Personal/bookclub-api/src/shared/errors/error.schemas.ts,
os erros de reading-records e os erros de clubs. Fixe estes códigos já observados:

| Situação | Status/código |
| --- | --- |
| body, params ou query inválidos; enum; texto vazio; limite | 400 INVALID_BODY, INVALID_PARAMS ou INVALID_QUERY conforme a entrada |
| bearer de sessão ausente/inválido | 401 UNAUTHORIZED |
| auth link expirado | use TOKEN_EXPIRED no fluxo de auth link; não trate como bearer de sessão genérico |
| falta de Membership/active club access | 403 FORBIDDEN |
| UserBook, annotation, ClubBook ou foreign resource inexistente | 404 NOT_FOUND; não vaze se pertence a outro usuário |
| transition inválida | 422 INVALID_READING_RECORD_TRANSITION |
| page além do total | 422 PAGE_COUNT_EXCEEDED |
| mesmo clientMutationId com command diferente | 409 IDEMPOTENCY_KEY_REUSED |

Create retorna 201, replay idêntico 200, GET/PATCH 200, DELETE 204 sem
body. `IDEMPOTENCY_KEY_REUSED` é o único 409 novo desta proposta. Não deixe
status escolher depois, não invente outros nomes e só crie código adicional se
a revisão dos arquivos acima provar que nenhum código existente expressa o
caso. Clientes ramificam no code, nunca na message, preservam código
desconhecido e redigem logs sem tokens/texto privado.

## 12. Tarefas de API

### API-00 — baseline e proveniência

Dono: worker API. Depende: nenhum. Arquivos:
contracts/bookclub-api-v1.openapi.json, contracts/README.md,
/Users/lgfrota/Projects/Personal/bookclub-api/openapi/v1/openapi.json somente
leitura e git status.

1. Registrar status, SHA do contrato, baseline 1bfc4be... e alterações alheias.
2. Rodar o check de contrato da raiz.
3. Fazer diagnóstico de F03/F06/F08/F09 sem aguardar schema novo.
4. Não declarar runtime/deploy.

Done: proveniência e bloqueios têm saída observável; nenhuma alteração alheia
entra no diff.

### API-01 — mapa de operação e erros

Dono: worker API. Depende: API-00. Arquivos:
app-ios/Bookclub/ClubContractTransport.swift,
app-ios/Bookclub/UserBookService.swift,
app-android/app/src/main/java/com/bookclub/app/core/product/ProductRepository.kt,
app-android/app/src/main/java/com/bookclub/app/core/network/OperationId.kt,
app-android/app/src/main/java/com/bookclub/app/core/network/ApiClient.kt e
OpenAPI versionado.

Mapeie método, caminho, body, response, status e envelope para UserBook,
progress, shared, image, badges e safety. Marque rotas de anotação como ausentes
até B2; não monte URLs ad hoc.

Para o backend, cite arquivos existentes individualmente: `src/modules/v1/reading-records/reading-records.routes.ts`,
`reading-records.schemas.ts`, `reading-records.services.ts`,
`reading-records.repository.ts`; `src/modules/v1/clubs/club-books.routes.ts`,
`club-books.schemas.ts`, `club-books.services.ts`, `club-books.repository.ts`,
`club-books.presenter.ts`; `src/modules/v1/user-books/user-books.routes.ts`,
`user-books.schemas.ts`, `user-books.services.ts`, `user-books.repository.ts`,
`user-books.presenter.ts`; `src/modules/v1/safety/safety.repository.ts`; e
`infra/scripts/export-openapi.ts`. Um módulo de annotations ainda não existe e
deve ser rotulado PROPOSTA até criação. Done: operação e erro reais estão
citados por símbolo, sem nomes inventados.

### API-02 — add-from-Club e hidratação legacy

Dono: worker API. Depende: API-01, mas independente do novo recurso.
Reusar POST /v1/user-books (createUserBook), aceitar 200 replay e 201
create, exigir source=google_books e externalId. O client Android chama
ProductRepository.addUserBook, não createUserBook. Manual/missing ID exibe
indisponível; não invente endpoint. Done: exatamente um UserBook no primeiro add,
nenhum UserBook duplicado no replay; não criar ReadingRecord, ClubReading ou
reread. A criação do novo UserBook não deve ser proibida.

### API-03 — schema, CRUD, autorização e privacy

Dono: worker API. Depende: API-01 e B0; nunca depende de OpenAPI gerado nem de
G1. Leia e mapeie os arquivos existentes
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/user-books/user-books.routes.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/user-books/user-books.schemas.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/user-books/user-books.services.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/user-books/user-books.repository.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/user-books/user-books.presenter.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/reading-records/reading-records.routes.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/reading-records/reading-records.schemas.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/reading-records/reading-records.services.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/reading-records/reading-records.repository.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-books.routes.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-books.schemas.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-books.services.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-books.repository.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-books.presenter.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-memberships.policy.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-memberships.services.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/src/modules/v1/clubs/club-memberships.repository.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/infra/db/schemas/user-book-schema.ts`,
`/Users/lgfrota/Projects/Personal/bookclub-api/infra/db/schemas/club-schema.ts`, e
`/Users/lgfrota/Projects/Personal/bookclub-api/infra/scripts/export-openapi.ts`.
O módulo novo de annotations e os arquivos de migration são PROPOSTA e devem
ser nomeados pelo worker depois dessa leitura, não descritos como existentes.

Implemente o schema da seção 8, uma annotation owned pelo UserBook e uma tabela
de joins `(annotationId, clubBookId)` com unicidade, foreign keys e ON DELETE SET
NULL da associação com ReadingRecord, cascade somente por delete autorizado de
UserBook, owner/public DTOs, pagination, unknown-field rejection e idempotência.
Valide todos os ClubBooks em uma única transação: mesmo Book/edição, Membership
active, Club/Book disponíveis para adicionar/editar, no máximo um por Club e
nenhum alvo inválido; não faça publicação parcial. Inclua testes de dois
usuários, dois Clubs, VIEWER, ClubBook errado, IDs duplicados, dois ClubBooks do
mesmo Club, private, Club, Club fechado/archived, blocked/unblock,
departed/remove, Club/ClubBook delete, account/UserBook delete, ReadingRecord
delete, restrictions, report e cross-access.

Done: backend e migração passam focados localmente; nenhuma rota é dita
“existente” antes de B2/B3.

### API-04 — compatibilidade e cutover

Dono: worker API. Depende: API-03. Done: testes separam estado atual,
alvo e cutover; legacy owner GET/PATCH continuam; após cutover /shared sempre
notes: []; não há migração destrutiva nem inferência histórica.

### API-05 — progress + annotation atômicos

Dono: worker API. Depende: API-03; diagnóstico de API-06 não é gate.
Implemente apenas annotation nested sem page/record/clientMutationId, use
page/record externos, `clubBookIds` canônicos e command semântico completo no
idempotency, retorno APIReadingRecord sem annotation, criação de ReadingRecord
separada, persistência de progress + annotation + joins atômica, preservação de
novo record ID e finish retry isolado. Falha de createReadingRecord impede todos
os POSTs seguintes; falha de progress conserva o ID aceito e repete somente o
mesmo progress com mesmo ID/body. Reordenar o mesmo conjunto de ClubBooks com o
mesmo ID/body é replay; alterar o conjunto é 409.

Done: page-only verde; page+annotation transacional; falha validação não cria
meia operação; replay não duplica; casos 39/336, regressão de página, pending,
paused, finish e resposta perdida passam.

### API-06 — diagnóstico F03 independente

Dono: worker API. Depende: API-00. Arquivos:
src/modules/v1/clubs/club-books.repository.ts:listSharedForViewer,
src/modules/v1/clubs/club-readings.repository.ts,
src/modules/v1/clubs/club-readings.transitions.ts,
src/modules/v1/clubs/shared-reading-rounds.repository.ts e testes reais
correspondentes. Done: baseline import 39 dá tracked 0, avanço 40 dá 1,
pending sem record não inventa progresso, suspended congela baseline, e cada
conclusão é verified-nochange, inconclusive ou correção reproduzida.

### API-07 — Club image condicional

Dono: worker API. Depende: API-00, independente de API-03/API-08.
Use caminhos reais do módulo de clubs e teste membro A/B cold load autenticado,
replace/remove, status 404, bytes/MIME/dimensões e retry. Done: causa localizada
ou inconclusive; nenhuma foto real, serviço novo ou cache não autenticado.

### API-08 — account/avatar boundary

Dono: worker API para verificação. Depende: API-00, independente de
API-07. updateAccount não tem clientMutationId; não aplique generic domain
body ao PATCH de auth/profile. Confirme limite de 2048 no servidor, cliente iOS
1900 e que EXIF/editor permanecem nos apps. Done: nenhuma alteração API sem
causa observada.

### API-09 — badges dinâmicos

Dono: worker API para auditoria. Depende: API-00. Os 36 IDs observados
são baseline inspecionado, não hardcode permanente. Preserve IDs imutáveis e
estado server-earned desconhecido. Unknown com título legível e placeholder
acessível; zero-earned é fixture diferente de unknown. Compare source/generated
asset mapping, nunca hash de assets redimensionados entre plataformas.

Done: known/locked/unknown/zero-earned e 36/36 têm resultado observável. Sem
ID real, um incidente/build continua inconclusive, mesmo com testes verdes.

### API-10 — safety e evidence capture

Dono: worker API. Depende: API-03 e API-04. Atualize
src/modules/v1/safety/safety.repository.ts:captureTarget para publicações estruturadas públicas.
Teste pending sem reading, ReadingRecord completed/paused ou ClubReading
suspended/withdrawn com Membership ativa,
blocked/unblock, departed/restricted, Club fechado, Book archived, Club/ClubBook
delete, UserBook/account delete e ReadingRecord delete. Não rejeite withdrawn
quando a publicação ainda é autorizada; report é por publicação, sem active-reading
join, e captura somente text/reaction públicos e não mascarados que o viewer
realmente viu no Club solicitado, com Membership existente nesse alvo. Done:
evidence capture não envia texto privado/legacy, outra audiência ou campo
mascarado, status/código é exato, e cada ramo da tabela de segurança é
exercitado.

### API-11 — gerar, sincronizar e entregar

Dono: worker API até B2; worker apps em B3/B4; Astra em G5. Depende: B1
completo. A geração concreta existente no backend é `pnpm run openapi:generate`
(script `infra/scripts/export-openapi.ts`); valide com
`pnpm run openapi:check`, deixe `openapi/v1/openapi.json` no commit backend e
rode `pnpm check` na raiz backend. A sincronização só ocorre com SHA aprovado
full 40 hex:

~~~sh
cd /Users/lgfrota/Projects/Personal/bookclub-app
BOOKCLUB_FEEDBACK_APPROVED_SHA="<SHA_FULL_40_HEX_FORNECIDO>"
test "$BOOKCLUB_FEEDBACK_APPROVED_SHA" != "<SHA_FULL_40_HEX_FORNECIDO>"
test "$(printf '%s' "$BOOKCLUB_FEEDBACK_APPROVED_SHA" | grep -E '^[0-9a-f]{40}$')" = "$BOOKCLUB_FEEDBACK_APPROVED_SHA"
test -z "$(git -C ../bookclub-api status --porcelain)"
scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision "$BOOKCLUB_FEEDBACK_APPROVED_SHA"
scripts/contracts/check-bookclub-api.sh
~~~

O placeholder acima deve ser substituído somente pelo full SHA fornecido; nunca
use o baseline/pin stale, preencha uma referência antiga ou faça deploy/push
automático. Sem referência aprovada, o delivery backend local pode estar pronto
com migração, testes e artefato gerado; somente a integração de apps fica
blocked. G5 é revisão final, não pré-requisito para backend nem para diagnósticos
independentes dos apps.

## 13. Casos de aceite mínimos

| Caso | Resultado |
| --- | --- |
| 201 records em 100/100/1 | lista completa; sort/filter determinísticos |
| current completed + imported record | usa o `completedAt` de importação do record selecionado; não infere data real |
| selected completed sem completedAt | permanece em All; fica fora de Year/range |
| completed + reread paused | completed usa seu `completedAt`; paused usa `UserBook.createdAt` e ignora completed antigo |
| 2024-02-29 + timezone boundary | range local inclusivo/exclusivo correto |
| standalone sem page/record | aceito; page/snapshot null |
| standalone page + owned same-book record | aceito e snapshot escolhido pelo servidor |
| standalone com somente page, somente readingRecordId ou null explícito em qualquer um | 400 INVALID_BODY |
| page <0 ou não inteiro | 400 INVALID_BODY |
| page > snapshot | 422 PAGE_COUNT_EXCEEDED |
| readingRecordId foreign/non-owned/mismatched-Book | 404 NOT_FOUND |
| progress nested page/record | rejeitado; usa outer command |
| annotation sem text/reaction | rejeitado |
| text trim vazio com reaction | aceita e persiste text null |
| text trim vazio sem reaction | INVALID_BODY |
| POST/PATCH/DELETE same ID + same command | replay 200/200/204 |
| same ID + changed command | 409 IDEMPOTENCY_KEY_REUSED |
| DELETE replay depois da remoção | 204 antes de lookup |
| private / Club A+B / Club B | uma annotation, joins A+B, projeção contextual uma vez por Club; Club futuro não entra |
| public VIEWER | incluído uma vez; /shared legacy mantém projeção antiga |
| Club fechado/archived + public create/edit | 403 FORBIDDEN; owner mantém retract/delete/private CRUD |
| blocked A, unblock A | somente projeção A hidden/403; join A retido e restaura se ainda válido; B inalterado |
| departed/remove or Club/ClubBook delete | somente join afetado removido; os demais permanecem; último vira private + `clubBookIds=[]` |
| A+B com A fechado | remove A e edita text/reaction de B no mesmo PATCH; sem remoção, edição é rejeitada |
| invalid B em A+B | 400/403/404 conforme regra; nenhum join, publicação ou progresso parcial |
| reorder A+B with same ID / changed set with same ID | reorder é replay; conjunto alterado responde 409 IDEMPOTENCY_KEY_REUSED |
| join C after publication | não autoinscreve a annotation; somente seleção explícita |
| profile restriction / UserBook restriction / banned | profile-only / notes+reaction / profile+notes masked |
| report public masked/private legacy | only visible unmasked structured public; never private/legacy |
| delete ReadingRecord | annotation permanece; FK vira null |
| UserBook authorized delete | annotations cascade |
| pending, completed, suspended, withdrawn public | report somente para Membership active com publicação pública não mascarada visível |
| response lost vs accepted refresh fail | POST same ID/body vs GET-only |
| finish after accepted progress/note | retry somente finish |

## 14. Verificação e protocolo de entrega

Comandos de contrato e backend pertencem às raízes corretas:

~~~sh
# /Users/lgfrota/Projects/Personal/bookclub-app
scripts/contracts/check-bookclub-api.sh

# /Users/lgfrota/Projects/Personal/bookclub-api, somente se API mudou
pnpm check
~~~

Para implementação, git diff --check deve cobrir o diff completo do worker,
incluindo backend, migração, OpenAPI gerado e sincronização; o comando não pode
limitar-se a estes dois planos. Para esta rodada documentation-only, não repita
checks amplos que já estão verdes sem novo motivo. Valide Markdown, links locais,
exemplos JSON, DAG, F01–F14, sem wildcard/dynamic audience, e ausência de
ambiguidades com inspeção local.

O protocolo de worker é: fork fresco, fork_turns=none, leitura integral dos
documentos e regras, uma entrega com comandos/exit codes/evidência, e encerramento.
Abra worker novo somente para gaps acionáveis identificados pelo revisor; não
reutilize worker encerrado, não entre em ciclo de perguntas e não respawn pela
mesma entrada externa ausente. Um bloqueio externo é reportado de forma compacta
após concluir o trabalho independente.

Relatório por F-ID usa exatamente fixed, added, verified-nochange,
inconclusive ou blocked, com arquivos, comando, evidência, gate e próximo
handoff. Não declare concluído se schema, geração, sync aprovado ou teste
obrigatório estiver aberto.

## 15. Inventário visual e fontes

As imagens originais anexadas pelo usuário são parte do inventário e devem ter
observação textual; previews do repositório ReadingFeedback não substituem as
fotos relatadas. Referências efêmeras observadas:

| Arquivo original | Observação textual |
| --- | --- |
| /var/folders/vr/b3nmtv4n4630fqm258c5g8th0000gn/T/codex-clipboard-bc3f2bba-a5e5-46e8-93d8-f8ed26bebf6e.png | notas próprias e os demais estados vazios |
| /var/folders/vr/b3nmtv4n4630fqm258c5g8th0000gn/T/codex-clipboard-5f03821f-7bf8-45a2-b262-16b758c655b3.png | biblioteca pessoal em 39/336 |
| /var/folders/vr/b3nmtv4n4630fqm258c5g8th0000gn/T/codex-clipboard-72181e2a-a2ba-45fb-9c1f-102227f1691d.png | ranking/history em zero |
| /var/folders/vr/b3nmtv4n4630fqm258c5g8th0000gn/T/codex-clipboard-1409e348-9be7-4608-975a-6f837b69e398.png | Biblioteca em visualização de lista: Concluído truncado para Con |

Os arquivos podem expirar; as observações acima são a evidência textual
autocontida. Previews auxiliares existentes continuam auxiliares e devem ser
rotulados como baseline, nunca como as fotos originais.
