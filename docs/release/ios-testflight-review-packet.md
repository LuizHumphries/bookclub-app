# Pacote de revisão — TestFlight externo do Bookclub Staging

> **RASCUNHO OPERACIONAL — NÃO SUBMETER.** Preparado em 2026-09-04 para
> `com.bookclub.app.staging`. Usar somente depois de preencher os campos
> `PENDENTE`, publicar os documentos legais e validar o build exato.

## Estado do candidato

- Plataforma: iOS, TestFlight externo para amigos fora da equipe App Store Connect.
- App no App Store Connect: Bookclub; bundle ID `com.bookclub.app.staging`.
- Serviço no archive local: `https://bookclub-api-staging.vercel.app`.
- Versão/build local: `0.1.0 (2)`, com assinatura verificada. Ainda não é o
  candidato final: os destinos legais estão vazios e os controles UGC incompletos.
  Confirmar o próximo número disponível quando o candidato final estiver pronto.
- Commit e hash do artefato: **PENDENTE — registrar após o archive**.
- Contato de revisão: **PENDENTE — nome, e-mail e telefone do operador**.
- Conta de revisão: já existe uma entrada no App Store Connect; **PENDENTE —
  validar acesso, permanência e dados de demonstração**. Credenciais permanecem
  fora do repositório.
- Política de Privacidade: **PENDENTE — URL pública HTTPS**.
- Termos/Padrões da Comunidade: **PENDENTE — URL pública HTTPS**.
- Canal de feedback/denúncia: **PENDENTE — e-mail monitorado e testado**.

## Descrição da beta

> Bookclub ajuda leitores a organizar livros, acompanhar o progresso de leitura e
> compartilhar leituras em clubes privados. Esta versão beta usa um serviço de
> staging e é destinada a testadores convidados.

## What to Test

> Teste criação de conta, verificação de e-mail e recuperação de senha; acesso à
> Política de Privacidade e aos Termos da Comunidade; busca de livros, biblioteca
> e progresso de leitura; criação de clubes, convites e compartilhamento de notas;
> e exclusão da conta. Informe a tela, a ação e o horário aproximado no feedback.
> Não inclua senhas, códigos, links de recuperação ou links de convite. Push não
> faz parte desta rodada.

**Ajustar antes de enviar:** o texto sobre denúncia, bloqueio e moderação só pode
ser acrescentado depois que esses fluxos forem implementados e testados. Hoje a
gestão de membros por proprietário/administrador existe; denúncia geral,
proteção contra abuso, filtro e fila de moderação são futuros.

**Bloqueio de submissão:** não enviar este build para TestFlight externo enquanto
denúncia contextual, bloqueio efetivo, moderação operacional, contato publicado
e resposta a denúncias não estiverem implementados, testados e coerentes com os
Termos/Padrões publicados. Remover esses passos do roteiro não torna o build apto
para submissão quando a experiência já expõe conteúdo de membros.

## Roteiro de revisão da Apple

Na conta de revisão, fornecer notas claras e sem dependência da caixa de entrada
do operador:

1. Abrir o app e seguir cadastro ou entrar com a conta fornecida; confirmar o
   ambiente de staging e a tela inicial.
2. Abrir **Conta** e acessar a Política de Privacidade, os Termos/Padrões e o
   suporte; as ações já existem no app, mas **PENDENTE — configurar os destinos
   publicados e confirmar que abrem sem login**.
3. Pesquisar um livro, adicioná-lo à biblioteca, registrar progresso, avaliação,
   nota e histórico.
4. Criar um clube, adicionar um livro e usar o convite fornecido; confirmar que
   a visibilidade dos dados compartilhados corresponde à política.
5. Para um cenário já implementado, usar as ações de proprietário/administrador
   para bloquear, desbloquear ou remover um membro.
6. Para cada fluxo futuro, anexar o caminho somente após implementação: aceitar a
   versão vigente dos termos; denunciar conteúdo/usuário; bloquear um membro;
   consultar o resultado da moderação e abrir recurso.
7. Usar uma conta descartável criada especificamente para o teste de exclusão,
   abrir **Conta → Excluir conta**, informar a senha e confirmar. Se ela for
   proprietária, primeiro transferir ou excluir o clube. Manter a conta de
   revisão persistente e o conteúdo semeado intactos para novos ciclos de
   revisão; não usar essa conta permanente no teste destrutivo. Não afirmar
   exclusão de backups, logs ou provedores até verificar os prazos reais.
8. Registrar resultado, build e falhas sem capturar tokens, senhas, links de
   convite ou dados pessoais em screenshots/logs.

## Mapeamento preliminar para App Privacy

Este quadro é uma preparação para o formulário da Apple, não a resposta final.
Confirmar cada linha no build e na configuração real do backend/SDK; marcar
finalmente coleta, vínculo à identidade, finalidade e compartilhamento conforme o
questionário da Apple.

| Categoria observada | Evidência local | Finalidade provável | Estado |
|---|---|---|---|
| Nome e e-mail | Conta Better Auth e telas de conta | Conta, autenticação e comunicação transacional | Confirmar campos obrigatórios e vínculo |
| Identificador de usuário | Sessão/recursos de conta e clubes | Autenticação, autorização e associação de dados | Confirmar no formulário |
| Foto de perfil | JPEG enviado por `updateAccount`; miniatura local | Perfil e identificação em clubes | Confirmar armazenamento/compartilhamento |
| Biblioteca, progresso, avaliações e notas | Modelos de biblioteca/leitura e ClubBook | Funcionalidade pessoal e compartilhamento no clube | Confirmar que notas/avaliações podem ser vistas por membros |
| Clubes, convites e atividade de membros | Projeções de clubes e convites | Participação, convites e autorização | Confirmar visibilidade e retenção |
| Termos de busca | API encaminha busca ao Google Books | Pesquisa e obtenção de metadados | Confirmar dados enviados e parceiro |
| Imagens remotas e metadados de conexão | URLs de capas/imagens | Exibição de capas | Confirmar host e coleta indireta |
| IP, user-agent e eventos técnicos | Sessões e logs do backend | Segurança, diagnóstico e prevenção de abuso | PENDENTE — retenção e configuração de produção |
| E-mail transacional | Resend recebe destinatário, conteúdo e link | Verificação, recuperação e autenticação | PENDENTE — região, retenção e contrato |
| Jobs hospedados | Inngest e eventos do backend | Trabalho assíncrono | PENDENTE — campos e retenção efetivamente enviados |
| SDKs/identificadores | Manifesto iOS registra `UserDefaults` CA92.1; ausência de analytics no checkout | Funcionalidade do SDK/API | PENDENTE — auditar o archive e parceiros |

Não marcar “nenhum dado coletado”. O manifesto `PrivacyInfo.xcprivacy` não
substitui o formulário App Privacy. Pagamentos, anúncios, analytics, push e
identificadores de terceiros estão **PENDENTE — confirmar no artefato final**;
não descrevê-los como ativos ou ausentes sem evidência.

## Checklist antes de enviar

- [ ] Operador, contato, URLs públicas e audiência/idade preenchidos e revisados.
- [ ] Política de Privacidade e Termos/Padrões publicados em HTML HTTPS, sem
      login, e abertos a partir do app e de navegador desconectado.
- [ ] **Bloqueio de submissão satisfeito:** aceitação de termos, denúncia,
      bloqueio, moderação, recurso e resposta operacional implementados e
      testados; não enviar a beta externa enquanto qualquer controle faltar.
- [ ] Exclusão dentro do app testada; restrição de proprietário de clube e dados
      que podem permanecer estão documentados com prazos verificados.
- [ ] App Privacy preenchido a partir do archive e dos parceiros/SDKs reais.
- [ ] Conta de revisão persistente, dados de demonstração e instruções especiais
      validados sem credenciais no repositório.
- [ ] Versão, build, bundle ID, assinatura e origem de staging conferidos.
- [ ] Novo build processado e com a revisão exigida pela Apple satisfeita.
      O build `0.1.0 (1)` já está aprovado; reutilizar o grupo Friends existente
      (0 testadores e link público com limite de 20 na inspeção de 2026-09-04).
- [ ] Teste físico via TestFlight concluído; links funcionam com e sem sessão;
      logs e screenshots não contêm tokens ou credenciais.

Referências: [Apple TestFlight overview](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview/),
[Provide test information](https://developer.apple.com/help/app-store-connect/test-a-beta-version/provide-test-information),
[App Review Guidelines — UGC](https://developer.apple.com/app-store/review/guidelines/#user-generated-content),
[Apple account deletion](https://developer.apple.com/support/offering-account-deletion-in-your-app/),
e [Manage App Privacy](https://developer.apple.com/help/app-store-connect/manage-app-information/manage-app-privacy/).
