# Privacy policy requirements for a Brazil-first launch

Researched on **2026-09-04** using legislation, regulator publications, platform documentation, and first-party examples. This is a drafting and launch reference, not a compliance certification. Recommendations below require validation against the actual production service. No store-console configuration or deployment was performed by this research.

## Where to publish and register it

| Surface | Required action | Authority |
| --- | --- | --- |
| Public website | Publish a stable page titled “Política de Privacidade,” accessible without an account. Use public HTML, not a PDF, with no geographic restriction or visitor editing. Identify the app/developer, contact, data uses/recipients, security approach, retention, and deletion. | [Google Play User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en) |
| Apple console | **App Store Connect → Apps → select app → App Privacy → Privacy Policy → Edit → Privacy Policy URL → Save**. The optional User Privacy Choices URL can point to privacy/deletion help. Apple says URL changes release with the next app version. | [Apple: Manage app privacy](https://developer.apple.com/help/app-store-connect/manage-app-information/manage-app-privacy) |
| Apple app | Provide an easily accessible privacy policy link inside the app. | [App Review Guidelines 5.1.1(i)](https://developer.apple.com/app-store/review/guidelines/#data-collection-and-storage) |
| Google console | **Play Console → select app → Policy and programs → App content → Privacy policy → Start** (or **Manage**) **→ hosted URL → Save**. Sidebar grouping may be under Monitor and improve; the official instructions identify the Policy and programs → App content path. | [Google: Prepare your app for review](https://support.google.com/googleplay/android-developer/answer/9859455?hl=en_EN) |
| Android app | Provide privacy policy text or a link inside the app. All apps must supply a policy, even those declaring no personal/sensitive data. | [Google Play User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en) |
| Store disclosures | Separately complete Apple **App Privacy** and Google **App content → Data safety**. A policy URL does not replace either form. Include relevant SDK and service data practices and keep declarations consistent with released behavior. | [Apple: Manage app privacy](https://developer.apple.com/help/app-store-connect/manage-app-information/manage-app-privacy), [Google: Data safety](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en) |

**Implementation recommendation:** use the same canonical Brazilian Portuguese policy URL on both platforms; link it before registration and from account/settings. These exact in-app placements are a recommendation, not named store requirements. A plain static page with no analytics or advertising reduces the website's additional data processing.

## Account deletion is a separate launch requirement

**Apple policy:** account-creating apps must let users initiate account deletion in-app. An ordinary reading app cannot require a phone call, email, or customer-service flow. Reasonable identity confirmation is allowed. If future subscriptions remain active, explain billing and provide subscription management; Apple permits scheduling deletion after subscription expiration only when immediate deletion remains available. [Apple: Offering account deletion](https://developer.apple.com/support/offering-account-deletion-in-your-app/)

**Google policy:** provide both an in-app deletion path and a working web resource, entering the latter in the **Data safety form's account/data deletion URL field**. The external page must name the app/developer and let people request deletion without reinstalling the app. A prominently placed support email or form is acceptable. An anchored, prominent section of the privacy policy can qualify. Explain retained data and legitimate reasons; merely disabling an account is insufficient. [Google: Account deletion requirements](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en)

**Recommendation:** publish a dedicated deletion-help page or prominent policy anchor with an actively monitored request channel, and verify the backend erases or lawfully retains the associated records described there. Documentation alone cannot establish that deletion works.

## Brazil: required substance and risk reduction

**Law — LGPD:** it applies to relevant processing in Brazil and offerings to people located there. Article 9 requires clear access to purposes, processing method/duration, controller identity/contact, sharing, responsibilities, and article 18 rights. Assign a legal basis to each purpose; generic consent is invalid. Articles 15–16 require ending unnecessary processing and govern permitted retention. Articles 42–46 impose liability/security duties, subject to statutory defenses; outsourcing does not itself remove them. [LGPD, arts. 3, 7–9, 15–18, 42–46](https://www.planalto.gov.br/ccivil_03/_ato2015-2018/2018/lei/l13709compilado.htm)

**Law — consumer protection:** for a Brazilian consumer service, use clear Portuguese disclosures. Do not promise zero responsibility, make users waive statutory rights, shift all responsibility to Apple/Google/hosting vendors, or insert blanket no-refund clauses. The Consumer Defense Code limits these clauses, including articles 25 and 51. [CDC, arts. 25, 31, 51](https://www.planalto.gov.br/ccivil_03/leis/l8078compilado.htm)

**Regulator guidance — lawful basis:** assess contract necessity for account/core service delivery, legal obligation for genuinely mandatory records, and a documented legitimate-interest assessment for appropriate security/abuse prevention. These mappings are recommendations to validate, not automatic approvals. ANPD's guidance asks for purpose, necessity, and balancing/safeguards; legitimate interest does not apply to sensitive personal data. Avoid treating acceptance of a privacy notice as blanket consent for every purpose. [ANPD: Legitimate-interest guidance, published 2024-02-02](https://www.gov.br/anpd/pt-br/assuntos/noticias/anpd-lanca-guia-orientativo-sobre-legitimo-interesse)

**Regulation — small operators:** qualifying small agents may use simplified records and need not appoint an encarregado, but must still maintain a data-subject contact channel and proportionate security. Eligibility exclusions include high-risk processing and specified revenue/group limits; being a solo developer does not establish exemption. Remaining LGPD principles, legal bases, and rights continue to apply. [ANPD Resolution 2/2022, arts. 2–6, 9, 11–12](https://www.gov.br/anpd/pt-br/acesso-a-informacao/institucional/atos-normativos/regulamentacoes_anpd/resolucao-cd-anpd-no-2-de-27-de-janeiro-de-2022)

**Recommendation — reduce personal financial exposure structurally:** ask a Brazilian accountant and lawyer whether operating through a properly maintained LTDA/SLU fits the business. DREI distinguishes unlimited individual-entrepreneur liability from a limited company's quota-based liability. This is more relevant to personal-asset separation than aggressive privacy-policy wording. [DREI: Business-form FAQ](https://www.gov.br/empresas-e-negocios/pt-br/drei/arquivos/faq/perguntas-frequentes)

An LTDA is not immunity: capital contributions, abuse and mixing personal/business assets matter, and consumer law includes additional grounds for disregarding legal personality. Keep entity identity, contracts, accounts, and records consistent. [Civil Code, arts. 49-A, 50, 1.052](https://www.planalto.gov.br/ccivil_03/leis/2002/l10406compilada.htm), [CDC, art. 28](https://www.planalto.gov.br/ccivil_03/leis/l8078compilado.htm)

**Drafting recommendation:** describe only verified safeguards; avoid guarantees such as “100% secure,” “no third party can access data,” “all data is immediately deleted,” or “we never collect personal data.” Have Brazilian privacy/consumer counsel review the final policy, retention grounds, age strategy, and separate future subscription terms. Review is advice, not a store-mandated approval step.

## Retention, rights, incidents, and overseas vendors

**Rights:** provide a real request channel for confirmation/access, correction, applicable anonymization/blocking/deletion, regulated portability, sharing information, consent choices/revocation, and applicable objection/review rights. Requests are first directed to the controller; ANPD offers complaint/petition channels. [ANPD: Data-subject guidance](https://www.gov.br/anpd/pt-br/assuntos/titular-de-dados-1), [ANPD: Petitions and complaints](https://www.gov.br/anpd/pt-br/canais_atendimento/cidadao-titular-de-dados/denuncia-peticao-de-titular-referente-lgpd)

**Retention recommendation:** validate separate schedules for active account data, deleted accounts, database backups, emails, authentication/security logs, background-job history, and future purchase records. Do not invent a 30/90-day deletion promise before verifying infrastructure configuration. Explain the actual categories, purposes, periods or meaningful criteria, and legally justified exceptions.

**Law — access logs:** Marco Civil article 15 requires six months of application-access logs for legal-entity application providers operating professionally, in an organized manner, for economic purposes; specific preservation orders can also apply. This is not a blanket six-month minimum for all reading/content data. Confirm applicability and implement the corresponding protected log policy. [Marco Civil, arts. 5(VIII), 15–17](https://www.planalto.gov.br/ccivil_03/_ato2011-2014/2014/lei/l12965.htm)

**Regulation — incidents:** prepare a response process rather than relying on a security disclaimer. Report qualifying incidents to ANPD and affected people within the applicable deadline: the general rule is three business days from knowledge that personal data was affected; qualifying small-agent extensions require confirmed eligibility. Keep incident records for at least five years. [ANPD incident guidance, updated 2026-08-26](https://www.gov.br/anpd/pt-br/canais_atendimento/agente-de-tratamento/comunicado-de-incidente-de-seguranca-cis), [Resolution 15/2024](https://bibliotecadigital.mj.gov.br/bitstream/1/12879/2/RES_ANPD_2024_15.html), [Resolution 2/2022, art. 14](https://www.gov.br/anpd/pt-br/acesso-a-informacao/institucional/atos-normativos/regulamentacoes_anpd/resolucao-cd-anpd-no-2-de-27-de-janeiro-de-2022)

**Regulation — international transfers:** a Brazil-only storefront does not mean Brazil-only processing. Inventory hosting, database, email, job processing, support, and notification vendors, including their subprocessors/regions. Transfers require both an appropriate processing legal basis and a valid transfer mechanism. Resolution 19 approved ANPD standard clauses; its 12-month contractual adoption period has passed. For transfers covered by article 17, publish clear Portuguese information including destination countries, purpose/duration/method, controller contact, sharing, responsibilities/security, and rights; supply the clauses on request subject to protected secrets. Do not claim safeguards without confirming contracts. [ANPD Resolution 19/2024, arts. 2, 9, 17](https://www.gov.br/anpd/pt-br/acesso-a-informacao/institucional/atos-normativos/regulamentacoes_anpd/resolucao-cd-anpd-no-19-de-23-de-agosto-de-2024)

ANPD now recognizes EU adequacy under Resolution 32/2026. Do not assume US providers qualify under that decision, or that GDPR clauses automatically satisfy ANPD requirements. [ANPD: International transfers](https://www.gov.br/anpd/pt-br/assuntos/assuntos-internacionais/transferencia-internacional-de-dados)

## Children and adolescents: current law, not a future consideration

**Law:** ECA Digital (Law 15.211/2025) has been effective since **2026-03-17** and covers services directed to children/adolescents **or likely accessed by them**. A generic “18+” sentence does not by itself settle that factual test. A general-interest social reading service needs an intentional audience/age/safety assessment before Brazil launch. [ECA Digital, arts. 1, 41-A](https://www.planalto.gov.br/ccivil_03/_ato2023-2026/2025/lei/l15211.htm)

**Regulator guidance:** ANPD currently publishes preliminary age-assurance guidance under the law and Decree 12.880/2026; definitive guidance was still described as forthcoming in the retrieved official material. Its published schedule is not a suspension of the law. Match actual product safeguards and store audience declarations; do not copy a US “under 13” paragraph as Brazil compliance. [ANPD: ECA Digital and age-assurance guidance](https://www.gov.br/anpd/pt-br/assuntos/eca-digital)

The best interests of children/adolescents must prevail when their data is processed; ANPD explains that LGPD legal bases must be evaluated with this condition. [ANPD: Enunciado on children/adolescents, 2023](https://www.gov.br/anpd/pt-br/assuntos/noticias/anpd-divulga-enunciado-sobre-o-tratamento-de-dados-pessoais-de-criancas-e-adolescentes)

## Future Apple/Google purchases without card handling

**Technical fact:** Google Play Billing returns purchase tokens and order identifiers; Apple transaction payloads can include product/transaction identifiers, dates, subscription expiration, account association, price/currency, and refund/revocation information. These are distinct from card credentials and can still be personal data when linked to an account. [Google Billing overview, updated 2026-09-01](https://developer.android.com/google/play/billing/), [Apple transaction payload](https://developer.apple.com/documentation/appstoreserverapi/jwstransactiondecodedpayload)

**Store declarations:** Apple excludes payment information from collection disclosure when the payment service receives it outside the app and the developer never accesses it. Google similarly excludes payment-service data collected directly under that service's terms when the app never accesses it, but explicitly calls out purchase history and fraud data received by the app for separate assessment. [Apple: App privacy details](https://developer.apple.com/app-store/app-privacy-details/), [Google: Data safety payment-service FAQ](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)

**Drafting recommendation:** if no paid feature is live, make that current fact clear. A future-facing paragraph may explain that planned purchases use App Store/Google Play billing and that the app is designed not to receive/store card numbers, expiry dates, or CVV. Before activating billing, disclose the actual transaction/entitlement fields, purposes, recipients and retention, then update store declarations. Do not say “we receive no payment data” or promise universal non-liability for store transactions. Account deletion and subscription cancellation need separately verified behavior.

## First-party examples worth learning from

These are writing references, not validated LGPD templates or evidence that their operators comply with Brazilian law. Use structure and specificity; do not copy their legal clauses, data inventory, countries, or age limits.

| Example | Useful pattern | Important limit |
| --- | --- | --- |
| [Literal](https://literal.club/privacy-policy) | Directly identifies the controller, lists book/shelf/review content and provider categories, and gives access/correction/deletion routes in short paragraphs. | Very brief; expand for Bookclub's real retention, transfers, Brazilian rights, and SDK behavior. No effective date was visible in retrieved text. |
| [The StoryGraph](https://app.thestorygraph.com/privacy) | Separates logs/device/business data, legal grounds, retention, overseas processing, and external-link scope. | Its broad collection/payment language and external-site liability disclaimer are not suitable for automatic reuse in Brazil. Retrieved policy is effective 2021-01-14. |
| [Bookclubs](https://bookclubs.com/privacy-policy) | Explicitly explains which profile information other club members/admins can see—particularly relevant to shared reading activity. | US-oriented, broader tracking/marketing scope and under-13 language do not map to this app. Page displays “Effective 12/5/2022.” |

## Information still requiring owner/production confirmation

- Controller's exact legal identity, business form, and monitored privacy contact; do not invent or publish an unconfirmed identity/contact.
- Actual live hosting/database/email/job/notification providers, regions, transfer terms, backups and retention configuration.
- Public versus club-only visibility of profiles, reading history, ratings, notes, invitations and membership data.
- Released SDK/network behavior (including any automatic collection), not only whether a feature currently exposes a registration button.
- Working in-app account deletion, external request handling, and removal or justified retention in vendors/backups.
- Intended audience, expected minor access, and corresponding product safeguards under current Brazilian law.
- Whether payments are currently enabled; add concrete purchase processing only when implemented.

This research does not establish those production facts. It supports a precise policy and a targeted Brazilian legal review once they are confirmed.
