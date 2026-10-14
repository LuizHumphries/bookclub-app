import Foundation
import SwiftUI

struct ReactionsRowView: View {
    let row: ReactionProjection
    let scope: ReactionsScope
    let copy: BookclubCopy
    let onAudience: () -> Void
    let onDelete: () -> Void
    let onHide: () -> Void
    let onReport: () -> Void
    let canMutateViewer: Bool
    let viewerName: String?
    let viewerImage: String?
    @State private var isShowingOwnerActions = false

    private var viewerCanMutate: Bool {
        guard canMutateViewer else { return false }
        guard scope == .club else { return true }
        return row.isViewer && row.viewerIdentityKnown && row.audience != nil
    }

    private var isOwned: Bool { scope == .yours || row.isViewer }
    private var canOpenOwnerActions: Bool {
        viewerCanMutate && isOwned && !row.profileRestricted && !row.notesRestricted
    }

    private var displayedAuthorName: String {
        guard scope == .club else { return copy.reactionsYou }
        if row.profileRestricted { return copy.clubMemberRestrictedFallback }
        if row.isViewer { return copy.reactionsYou }
        return row.authorName ?? copy.clubMemberFallback
    }

    private var memberIdentityName: String {
        if scope == .club {
            if row.profileRestricted {
                return displayedAuthorName
            }
            if let authorName = row.authorName, !authorName.isEmpty {
                return authorName
            }
            if row.isViewer {
                return viewerName ?? displayedAuthorName
            }
            return displayedAuthorName
        }
        return viewerName ?? displayedAuthorName
    }

    private var accent: BookclubAccent { BookclubAccent.forKey(memberIdentityName) }

    private var rowAccessibilityLabel: String {
        copy.reactionsRowAccessibilityLabel(
            author: displayedAuthorName,
            reaction: row.reaction.displayName(copy: copy),
            page: row.page.map(copy.reactionsPage) ?? copy.reactionsWholeBook
        )
    }

    private var rowAccessibilityValue: String {
        var values = [row.text?.isEmpty == false ? copy.reactionsCommentaryPresent : copy.reactionsCommentaryAbsent]
        if let audience = row.audience {
            values.append(audienceLabel(audience))
        }
        return values.joined(separator: ", ")
    }

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.zero) {
            if isOwned { Spacer(minLength: BookclubSpace.zero) }
            VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.s1) {
                authorStrip
                reactionBody()
            }
            .padding(BookclubReactionsPageMetric.messageCardInset)
            .frame(maxWidth: BookclubSpace.s6 * 12, alignment: isOwned ? .trailing : .leading)
            .background(accent.messageFill)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.reactionMessage, style: .continuous))
        }
        .frame(maxWidth: .infinity, alignment: isOwned ? .trailing : .leading)
        .padding(.vertical, BookclubSpace.s1)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(rowAccessibilityLabel)
        .accessibilityValue(rowAccessibilityValue)
        .contentShape(Rectangle())
        .onTapGesture {
            guard canOpenOwnerActions else { return }
            isShowingOwnerActions = true
        }
        .accessibilityActions {
            if canOpenOwnerActions {
                Button(copy.reactionsMoreActions) { isShowingOwnerActions = true }
            }
        }
        .confirmationDialog(
            copy.reactionsMoreActions,
            isPresented: $isShowingOwnerActions,
            titleVisibility: .visible
        ) {
            if row.audience != nil {
                Button(copy.reactionsChangePrivacy, action: onAudience)
            }
            if scope == .club, row.isViewer {
                Button(copy.reactionsHide, action: onHide)
            }
            Button(copy.reactionsDeleteAction, role: .destructive, action: onDelete)
            Button(copy.bookCancel, role: .cancel) { }
        }
        .accessibilityActions {
            if canOpenOwnerActions {
                Button(copy.reactionsMoreActions) { isShowingOwnerActions = true }
            } else if scope == .club, !row.isViewer, row.viewerIdentityKnown, row.membershipID != nil {
                Button(copy.reactionsReport, action: onReport)
            }
        }
    }

    @ViewBuilder
    private func reactionBody() -> some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            if isOwned { Spacer(minLength: BookclubSpace.zero) }
            HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                ReactionGlyph(kind: row.reaction)
                VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.micro) {
                    Text(row.reaction.displayName(copy: copy))
                        .bookclubText(.headlineSm)
                        .foregroundStyle(accent.ink)
                        .multilineTextAlignment(isOwned ? .trailing : .leading)
                        .fixedSize(horizontal: false, vertical: true)
                    if let text = row.text, !text.isEmpty {
                        Text(text)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(accent.ink)
                            .multilineTextAlignment(isOwned ? .trailing : .leading)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                .frame(minWidth: BookclubReactionsPageMetric.minimumTextColumn, maxWidth: .infinity, alignment: isOwned ? .trailing : .leading)
            }
        }
    }

    @ViewBuilder
    private var authorStrip: some View {
        if row.isViewer || scope == .yours {
            HStack(spacing: BookclubSpace.stackSm) {
                Spacer(minLength: BookclubSpace.zero)
                Text(displayedAuthorName)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(accent.ink)
                    .fixedSize(horizontal: false, vertical: true)
                    .multilineTextAlignment(.trailing)
                BookclubAvatar(
                    remoteImage: row.profileRestricted ? nil : (isOwned ? (viewerImage?.bookclubImage ?? row.authorImage?.bookclubImage) : row.authorImage?.bookclubImage),
                    remoteURL: row.profileRestricted ? nil : (isOwned ? (viewerImage?.bookclubImageURL ?? row.authorImage?.bookclubImageURL) : row.authorImage?.bookclubImageURL),
                    name: memberIdentityName,
                    size: BookclubSpace.avatarDefault
                )
            }
            .frame(maxWidth: .infinity, alignment: .trailing)
        } else {
            HStack(spacing: BookclubSpace.stackSm) {
                BookclubAvatar(
                    remoteImage: row.profileRestricted ? nil : row.authorImage?.bookclubImage,
                    remoteURL: row.profileRestricted ? nil : row.authorImage?.bookclubImageURL,
                    name: memberIdentityName,
                    size: BookclubSpace.avatarDefault
                )
                Text(displayedAuthorName)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(accent.ink)
                    .fixedSize(horizontal: false, vertical: true)
                    .multilineTextAlignment(.leading)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if row.viewerIdentityKnown && row.membershipID != nil {
                    Button(action: onReport) {
                        Image(systemName: "flag")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(accent.ink)
                            .frame(width: BookclubReactionsPageMetric.rowActionPaint, height: BookclubReactionsPageMetric.rowActionPaint)
                            .frame(width: BookclubReactionsPageMetric.rowActionBox, height: BookclubReactionsPageMetric.rowActionBox)
                    }
                    .buttonStyle(BookclubPressStyle(scale: 0.9))
                    .accessibilityLabel(copy.reactionsReport)
                }
            }
        }
    }

    private func audienceLabel(_ audience: UserBookAnnotationAudience) -> String {
        switch audience.visibility {
        case .allClubs: copy.bookNoteAudienceAllClubs
        case .private, .unknown: copy.bookNoteAudiencePrivate
        case .club: copy.bookNoteAudiencePerClub
        }
    }
}
