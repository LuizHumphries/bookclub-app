import SwiftUI
import UIKit

/// Shared native intake for safety reports. Every entry point supplies a typed target,
/// so the sheet cannot accidentally report a neighboring note or member after a refresh.
struct SafetyReportSheet: View {
    let target: SafetyReportTarget
    let service: ClubContractService
    let supportURL: URL?

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    @State private var draft: SafetyReportDraft
    @State private var errorMessage: String?
    @State private var receipt: APISafetyReportReceipt?
    @State private var didCopyReference = false

    init(
        target: SafetyReportTarget,
        service: ClubContractService,
        supportURL: URL? = LegalAccessConfiguration().supportURL,
        initialReason: SafetyReportReason? = nil,
        initialExplanation: String = "",
        initialErrorMessage: String? = nil,
        initialReceipt: APISafetyReportReceipt? = nil,
        initiallySubmitting: Bool = false,
        initiallyFailed: Bool = false
    ) {
        self.target = target
        self.service = service
        self.supportURL = supportURL
        var initialDraft = SafetyReportDraft(
            target: target,
            reason: initialReason,
            explanation: initialExplanation
        )
        if initiallySubmitting {
            _ = initialDraft.beginSubmission()
        }
        if initiallyFailed {
            _ = initialDraft.beginSubmission()
            initialDraft.markFailed()
        }
        _draft = State(initialValue: initialDraft)
        _errorMessage = State(initialValue: initialErrorMessage)
        _receipt = State(initialValue: initialReceipt)
    }

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }
    private var isSubmitting: Bool { draft.phase == .submitting }

    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            bottomPadding: BookclubSpace.stackLg,
            showsTopScrim: false
        ) {
            Text(copy.safetyReportTitle)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)

            Text(copy.safetyReportBody)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            Text(targetContext)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            if let receipt {
                BookclubNotice(text: copy.safetyReportSent, isError: false)
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.safetyReportReference)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(receipt.reportID)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .textSelection(.enabled)
                    Button {
                        UIPasteboard.general.string = receipt.reportID
                        didCopyReference = true
                    } label: {
                        Label(
                            didCopyReference ? copy.safetyReportReferenceCopied : copy.safetyReportCopyReference,
                            systemImage: "doc.on.doc"
                        )
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    Button(copy.safetyReportSupport) {
                        guard let supportURL else {
                            errorMessage = copy.supportUnavailable
                            return
                        }
                        openURL(supportURL) { accepted in
                            errorMessage = accepted ? nil : copy.legalLinkOpenFailed
                        }
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                }
                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }
            } else {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.safetyReportReasonLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                    Picker(
                        copy.safetyReportReasonLabel,
                        selection: Binding(
                            get: { draft.reason },
                            set: {
                                draft.setReason($0)
                                if draft.phase == .editing { errorMessage = nil }
                            }
                        )
                    ) {
                        Text(copy.safetyReportChooseReason).tag(nil as SafetyReportReason?)
                        ForEach(SafetyReportReason.allCases, id: \.self) { value in
                            Text(reasonLabel(value)).tag(Optional(value))
                        }
                    }
                    .pickerStyle(.menu)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .disabled(isSubmitting)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.safetyReportExplanationLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurface)
                    TextEditor(
                        text: Binding(
                            get: { draft.explanation },
                            set: {
                                draft.setExplanation($0)
                                if draft.phase == .editing { errorMessage = nil }
                            }
                        )
                    )
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .accessibilityLabel(copy.safetyReportExplanationLabel)
                        .frame(minHeight: BookclubSafetyReportMetric.editorMinimumHeight)
                        .padding(BookclubSpace.stackSm)
                        .background(BookclubColor.surfaceContainerLow, in: RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                        .overlay {
                            RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                                .stroke(BookclubColor.outlineVariant, lineWidth: 1)
                        }
                        .overlay(alignment: .topLeading) {
                            if draft.explanation.isEmpty {
                                Text(copy.safetyReportExplanationPlaceholder)
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .padding(.horizontal, BookclubSpace.stackSm + 4)
                                    .padding(.vertical, BookclubSpace.stackSm + 4)
                                    .allowsHitTesting(false)
                            }
                        }
                        .disabled(isSubmitting)
                }

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }
            }

            if receipt == nil {
                Button {
                    submit()
                } label: {
                    Text(draft.phase == .failed ? copy.safetyReportRetry : copy.safetyReportSubmit)
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSubmitting))
                .disabled(isSubmitting || draft.reason == nil)
            }

            Button(receipt == nil ? copy.cancelAction : copy.doneAction) {
                dismiss()
            }
            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            .disabled(isSubmitting)
        }
        .interactiveDismissDisabled(isSubmitting)
        // This form is tall enough that the medium detent hides its required
        // dismissal action. Open expanded so Cancel is available immediately;
        // the page remains scrollable for larger accessibility sizes.
        .bookclubSheet([.large])
    }

    private func reasonLabel(_ value: SafetyReportReason) -> String {
        switch value {
        case .harassment: copy.safetyReportHarassment
        case .hate: copy.safetyReportHate
        case .sexualContent: copy.safetyReportSexualContent
        case .threats: copy.safetyReportThreats
        case .privacy: copy.safetyReportPrivacy
        case .spam: copy.safetyReportSpam
        case .other: copy.safetyReportOther
        }
    }

    private func submit() {
        guard !isSubmitting else { return }
        let submission: SafetyReportSubmission?
        if draft.phase == .failed {
            submission = draft.retry()
        } else {
            submission = draft.beginSubmission()
        }
        guard let submission else {
            errorMessage = copy.safetyReportChooseReason
            return
        }
        errorMessage = nil
        Task {
            do {
                let submitted = try await service.submitSafetyReport(
                    target: submission.target,
                    reason: submission.reason,
                    explanation: submission.explanation,
                    clientMutationID: submission.clientMutationID
                )
                receipt = submitted
                draft.markSent()
            } catch is CancellationError {
                draft.markCancelled()
            } catch {
                draft.markFailed()
                errorMessage = submissionMessage(for: error)
            }
        }
    }

    private var targetContext: String {
        switch target {
        case .clubDetails: copy.safetyReportTargetClub
        case .memberProfile: copy.safetyReportTargetMember
        case .sharedNote: copy.safetyReportTargetNote
        case .pageReaction: copy.safetyReportTargetPageReaction
        case .communityNote: copy.safetyReportTargetCommunityNote
        }
    }

    private func submissionMessage(for error: Error) -> String {
        safetyReportSubmissionMessage(for: error, copy: copy)
    }
}
