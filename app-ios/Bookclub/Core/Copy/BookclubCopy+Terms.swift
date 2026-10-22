import Foundation

extension BookclubCopy {
    // MARK: Current Terms

    func termsAcceptanceStatement(effectiveDate: String) -> String {
        localized(
            "I have read and accept the Terms and Community Standards effective {date}.",
            "Li e aceito os Termos e padrões da comunidade vigentes em {date}."
        ).replacingOccurrences(of: "{date}", with: effectiveDate)
    }
    var termsAcceptanceRequired: String {
        localized("Accept the current Terms to continue.", "Aceite os Termos atuais para continuar.")
    }
    var termsUnavailable: String {
        localized("The current Terms are unavailable. Try again later.", "Os Termos atuais estão indisponíveis. Tente novamente mais tarde.")
    }
    var termsLoading: String {
        localized("Loading current Terms…", "Carregando os Termos atuais…")
    }
    var termsUpdated: String {
        localized("The Terms changed. Review and accept the current version to continue.", "Os Termos mudaram. Leia e aceite a versão atual para continuar.")
    }
    var readCurrentTerms: String {
        localized("Read current Terms", "Ler os Termos atuais")
    }

    func termsErrorMessage(code: String?) -> String? {
        switch code {
        case "TERMS_NOT_PUBLISHED": return termsUnavailable
        case "TERMS_VERSION_OUTDATED": return termsUpdated
        default: return nil
        }
    }
}
