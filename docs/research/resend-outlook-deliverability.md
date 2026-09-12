# Resend → Outlook deliverability: one test message in Junk

Research date: 2026-09-11

## Bottom line

One test message in Outlook Junk is not, by itself, evidence that Resend failed to deliver or that the domain is unauthenticated. Outlook’s filtering combines authentication with sender/domain/IP reputation, list accuracy, complaints, and content; Microsoft identifies junk complaints as a principal reputation signal. A new IP/domain also has little or no history. First inspect the message’s full Outlook headers, then fix any authentication/alignment failure before tuning content or volume. ([Microsoft Postmaster troubleshooting](https://substrate.office.com/ip-domain-management-snds/Postmaster/Troubleshooting))

## Most likely causes and what to do

### 1. Authentication or DMARC alignment is missing

In the Outlook message source, verify `Authentication-Results`:

- `spf=pass` for the envelope/return-path domain. SPF authorizes hosts for the `MAIL FROM` identity; Resend’s verified-domain setup publishes the SPF record that authorizes Resend. ([RFC 7208 §1](https://datatracker.ietf.org/doc/html/rfc7208#section-1), [Resend domain management](https://resend.com/docs/dashboard/domains/introduction))
- `dkim=pass` with a `d=` signing domain that is the same as, or an aligned parent of, the visible `From:` domain. A valid DKIM signature from an unrelated domain is not aligned for DMARC. ([RFC 7489 §3.1.1](https://datatracker.ietf.org/doc/html/rfc7489#section-3.1.1))
- `dmarc=pass`, meaning at least one passing SPF or DKIM result is aligned with the `From:` domain. With relaxed alignment, the organizational domains match; strict alignment requires an exact DNS-domain match. ([RFC 7489 §3.1](https://datatracker.ietf.org/doc/html/rfc7489#section-3.1))

Publish a DMARC TXT record at `_dmarc.<from-domain>`. Start with `p=none` plus aggregate reporting while validating every sender, then move to `quarantine` or `reject` only when all legitimate traffic passes. Resend recommends this progression; Microsoft recommends SPF, DKIM, and DMARC for all senders and says its high-volume policy requires DMARC alignment with SPF or DKIM. ([Resend DMARC guide](https://resend.com/docs/dashboard/domains/dmarc), [Microsoft Postmaster policies](https://substrate.office.com/ip-domain-management-snds/Postmaster/Policies))

Important distinction: Microsoft’s stricter all-three requirement applies to domains sending more than 5,000 messages/day to Outlook.com; a one-message test is below that threshold. Passing authentication is still the correct baseline, and a `p=quarantine` policy can itself route messages that fail DMARC to Junk. ([Microsoft Postmaster policies](https://substrate.office.com/ip-domain-management-snds/Postmaster/Policies))

### 2. New/low-history sender reputation

Outlook says previously unused IPs have no established reputation and are more likely to have delivery issues; it says a new IP may take a couple of weeks or sooner to ramp depending on volume, list accuracy, and complaint rate. Resend likewise recommends progressively increasing volume for a new domain/IP, keeping bounce rate below 4% and spam rate below 0.08%, and avoiding artificial third-party warm-up services. ([Microsoft Postmaster troubleshooting](https://substrate.office.com/ip-domain-management-snds/Postmaster/Troubleshooting), [Resend warm-up guide](https://resend.com/docs/knowledge-base/warming-up))

For this one-off test, do not manufacture engagement or send a burst of identical messages. Use a real, permissioned transactional event at a steady low rate, send only to valid recipients, and monitor bounces and spam complaints. Treat the first Outlook placement as a reputation signal to investigate, not as a reason to escalate volume.

### 3. From domain/subdomain choice and reputation isolation

Use a branded transactional subdomain such as `auth.example.com` or `notifications.example.com`, and keep the visible `From:` address on that same domain (or an intentionally aligned parent). Resend recommends subdomains to isolate reputation by sending purpose and make that purpose clear to mailbox providers. Do not use a lookalike domain. ([Resend: subdomain or root domain](https://resend.com/docs/knowledge-base/is-it-better-to-send-emails-from-a-subdomain-or-the-root-domain), [Resend domain management](https://resend.com/docs/dashboard/domains/introduction))

### 4. Links, HTML, and tracking signals

For a diagnostic resend, simplify the message: include a plain-text part, a short human-readable body, a replyable `From:` address, and at most a necessary HTTPS link on the same branded domain. Resend flags mismatched link domains, click-tracking redirects, open-tracking pixels, and `no-reply` senders as deliverability concerns; Microsoft advises reputable standard-format URLs and no phishing links. Disable click/open tracking for sensitive transactional mail while diagnosing. ([Resend Deliverability Insights](https://resend.com/docs/dashboard/emails/deliverability-insights), [Microsoft Postmaster troubleshooting](https://substrate.office.com/ip-domain-management-snds/Postmaster/Troubleshooting))

This is a diagnostic recommendation, not a claim that one link or a tracking pixel guarantees Junk placement. If authentication passes and the simplified version reaches Inbox, reintroduce links/features one at a time.

## List-Unsubscribe for this test

Do not add a fake or nonfunctional unsubscribe header just to improve a one-recipient transactional test. Resend says transactional mail (for example, account confirmations, password resets, and order confirmations) is generally exempt from an unsubscribe link; marketing/list mail should provide an easy opt-out. ([Resend unsubscribe guidance](https://resend.com/docs/knowledge-base/should-i-add-an-unsubscribe-link), [Resend transactional unsubscribe header](https://resend.com/docs/dashboard/emails/add-unsubscribe-to-transactional-emails))

If this is actually a bulk/list message, implement `List-Unsubscribe` and RFC 8058 one-click correctly, including `List-Unsubscribe-Post: List-Unsubscribe=One-Click`, an HTTPS POST endpoint, and DKIM coverage of both headers. A header without a working endpoint is not a deliverability fix. ([RFC 8058 §3.2](https://datatracker.ietf.org/doc/html/rfc8058#section-3.2), [Resend transactional unsubscribe header](https://resend.com/docs/dashboard/emails/add-unsubscribe-to-transactional-emails))

## Prioritized next actions

1. **Capture Outlook’s full headers** and record SPF, DKIM (`d=`), and DMARC results/alignment. Fix any `fail`, `none`, or unaligned result first.
2. **Verify the Resend domain/subdomain**: SPF and DKIM records are present and verified; `From:`, DKIM `d=`, SPF return-path, and `_dmarc` are intentionally aligned. Start DMARC at `p=none` with reports if the domain is not yet monitored.
3. **Repeat with a minimal transactional message**: plain text + simple HTML, replyable sender, no click/open tracking, no URL shortener/IP URL, and only same-domain HTTPS links.
4. **Build reputation gradually** with real opt-in traffic, clean addresses, consistent cadence, and no artificial warm-up. Watch Resend bounces/spam complaints against its 4% / 0.08% baselines.
5. **If auth passes but Outlook still junks it**, keep the exact headers and message body for comparison, test the simplified variant, and use Microsoft’s Outlook.com deliverability support path if the issue persists. Microsoft’s JMRP/SNDS tools are useful when there is enough Outlook volume/IP visibility to generate reputation feedback. ([Microsoft Postmaster troubleshooting](https://substrate.office.com/ip-domain-management-snds/Postmaster/Troubleshooting), [Microsoft sender services](https://substrate.office.com/ip-domain-management-snds/Postmaster/Services))

## Sources

- [Resend — Managing Domains](https://resend.com/docs/dashboard/domains/introduction)
- [Resend — Implementing DMARC](https://resend.com/docs/dashboard/domains/dmarc)
- [Resend — Deliverability Insights](https://resend.com/docs/dashboard/emails/deliverability-insights)
- [Resend — Domain and IP Warm-up Guide](https://resend.com/docs/knowledge-base/warming-up)
- [Resend — Subdomain or root domain](https://resend.com/docs/knowledge-base/is-it-better-to-send-emails-from-a-subdomain-or-the-root-domain)
- [Resend — Unsubscribe guidance](https://resend.com/docs/knowledge-base/should-i-add-an-unsubscribe-link)
- [Microsoft Outlook.com Postmaster — Policies](https://substrate.office.com/ip-domain-management-snds/Postmaster/Policies)
- [Microsoft Outlook.com Postmaster — Troubleshooting](https://substrate.office.com/ip-domain-management-snds/Postmaster/Troubleshooting)
- [Microsoft Outlook.com Postmaster — Services](https://substrate.office.com/ip-domain-management-snds/Postmaster/Services)
- [IETF RFC 7208 — SPF](https://datatracker.ietf.org/doc/html/rfc7208)
- [IETF RFC 7489 — DMARC](https://datatracker.ietf.org/doc/html/rfc7489)
- [IETF RFC 8058 — One-click unsubscribe](https://datatracker.ietf.org/doc/html/rfc8058)
