# Termos de Uso e Padrões da Comunidade — Bookclub

> **MINUTA — NÃO PUBLICAR AINDA.** Este documento separa o que existe no
> aplicativo atualmente do que precisa ser implementado antes de uma beta com
> conteúdo compartilhado. Preencher todos os campos `PENDENTE`, revisar com
> assessoria jurídica brasileira e publicar somente em uma URL HTTPS controlada.

**Vigência:** PENDENTE — data da publicação  
**Operador responsável:** Luiz Gustavo Humphries de Araujo Frota  
**Contato para suporte, denúncias e recursos:** bookclub.global.contact@gmail.com  
**URL canônica:** https://bookclub-api-staging.vercel.app/terms

## 1. Finalidade e aceitação

O Bookclub ajuda pessoas a organizar livros, acompanhar leituras e participar de
clubes privados. Ao criar uma conta ou usar uma função de clube, a pessoa deverá
confirmar a versão vigente destes Termos e Padrões da Comunidade. O registro da
versão e do momento da aceitação ainda é **PENDENTE — implementar no serviço e
confirmar no aplicativo**.

A aceitação destes termos é separada da Política de Privacidade. A Política de
Privacidade está em **https://bookclub-api-staging.vercel.app/privacy**. O público etário e o tratamento
de contas de menores são **PENDENTE — decisão do operador e avaliação jurídica**;
não inferir uma idade mínima apenas a partir desta minuta.

## 2. Conteúdo e comportamento esperado

Ao publicar ou compartilhar texto, imagem, avaliação, nota, convite ou outro
conteúdo no Bookclub, a pessoa deve:

- ter o direito de compartilhar o conteúdo e respeitar direitos autorais,
  privacidade e imagem de terceiros;
- manter linguagem respeitosa e não publicar ameaças, assédio, bullying,
  discriminação, fraude, spam, pornografia, exploração sexual, conteúdo sexual
  envolvendo menores ou instruções para causar dano;
- não tentar obter senha, código, token de autenticação ou convite de outra
  pessoa;
- não usar o serviço para automatizar abuso, contornar bloqueios ou prejudicar a
  disponibilidade do serviço.

Estas regras são a proposta de padrão para a beta. **PENDENTE — validação final
do operador, tradução editorial e definição das categorias de conteúdo proibido.**

## 3. Visibilidade e responsabilidade pelo conteúdo

Clubes são destinados a grupos privados, mas membros de um clube podem ver os
dados que a experiência compartilhada expõe, inclusive nome, imagem, avaliações,
notas e páginas acompanhadas quando retornados pelo serviço. A pessoa deve
revisar o público antes de compartilhar.

O conteúdo permanece sujeito à exclusão ou alteração necessária para cumprir
estes padrões, uma ordem válida ou uma solicitação de direitos. A política de
retenção, cópias de segurança e conteúdo que permanece após a exclusão da conta
é **PENDENTE — confirmar operação real e publicar prazos ou critérios**.

### Anotações da comunidade

Uma anotação pode ser publicada para outros leitores do livro com o interruptor
**Compartilhar com a comunidade**, sem nome ou perfil do autor. O texto está sujeito
aos padrões da seção 2, e a pessoa responde pelo que publica mesmo sem
identificação visível. Ela pode retirar a anotação a qualquer momento. Uma
anotação da comunidade pode ser denunciada no aplicativo; a operação consegue
identificar o autor para analisar o caso, e uma restrição aplicada ao conteúdo
oculta o texto da lista. **PENDENTE — confirmar a redação com a assessoria
jurídica e alinhar prazos e recurso à seção 5.**

## 4. Denúncia, bloqueio e moderação

### O que já existe no aplicativo

- Proprietários e administradores de clube têm ações de gestão de membros,
  incluindo bloquear, desbloquear e remover, conforme a autorização devolvida
  pelo servidor.
- A conta pode ser excluída no aplicativo em **Conta → Excluir conta**, com a
  senha atual; restrições de propriedade de clube estão descritas na minuta de
  [exclusão](account-deletion.pt-BR.md).

### O que não está concluído para uma beta com UGC

O contrato atual não oferece a membros comuns um fluxo geral de denúncia de
usuário ou conteúdo, nem uma fila de moderação, filtro de conteúdo ou proteção
contra abuso por proprietário/administrador. Portanto, não publicar esta minuta
como se esses controles já estivessem disponíveis.

Antes da submissão da beta, é necessário **PENDENTE — implementar e testar**:

1. denúncia contextual de usuário e conteúdo, com motivo, recibo e tratamento de
   falhas sem duplicação;
2. bloqueio efetivo entre membros, inclusive contra administradores, com
   persistência entre dispositivos e regras claras para convites e interações;
3. triagem com acesso restrito, remoção ou quarentena, suspensão e registro de
   auditoria;
4. contato do moderador, prazo de resposta, escalonamento para casos urgentes e
   processo de recurso;
5. filtro e revisão proporcional para texto e imagens antes e depois da
   publicação.

O contato de denúncia será **PENDENTE — endereço e processo operacional**. Não
enviar senhas, links de recuperação, tokens de convite ou códigos de acesso em
uma denúncia.

## 5. Medidas e recursos

Podemos ocultar ou remover conteúdo, limitar interações, bloquear ou suspender
contas e preservar evidências pelo período necessário para segurança, direitos
ou obrigação legal. Os critérios, os prazos e as exceções de retenção são
**PENDENTE — definir e alinhar à Política de Privacidade**.

Quando possível, informaremos a medida e o caminho de recurso. O canal, prazo e
responsável pelo recurso são **PENDENTE — preencher**. Nada nesta minuta deve
ser entendido como renúncia a direitos obrigatórios do consumidor ou da LGPD.

## 6. Segurança da conta

Cada pessoa deve manter suas credenciais em segredo e avisar o suporte sobre
acesso indevido. O Bookclub não pede senha, código de acesso ou token por e-mail.
O suporte público é **PENDENTE — e-mail monitorado**.

## 7. Alterações e contato

Publicaremos a versão vigente em **PENDENTE — URL HTTPS** e indicaremos a data
da última alteração. Dúvidas, denúncias e recursos devem usar **PENDENTE — canal
de contato**. O operador, endereço legal e jurisdição aplicável são **PENDENTE —
validar antes da publicação**.

### Referências de revisão

Para a submissão iOS, revisar [Apple App Review Guidelines, seção 1.2 sobre
conteúdo gerado por usuários](https://developer.apple.com/app-store/review/guidelines/#user-generated-content)
e manter contato publicado, filtragem, denúncia e bloqueio funcionais. A revisão
destes requisitos não substitui a implementação nem aprovação da Apple.
