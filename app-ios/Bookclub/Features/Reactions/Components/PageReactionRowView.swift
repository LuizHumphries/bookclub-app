import Foundation
import SwiftUI

struct PageReactionRowView: View {
    let reaction: APIPageReaction
    let copy: BookclubCopy
    let scope: ReactionsScope
    let isViewer: Bool
    let viewerName: String?
    let viewerPreset: String?
    let canMutateViewer: Bool
    let onDelete: () -> Void
    let onAudience: (() -> Void)?
    let onHide: (() -> Void)?
    let onReport: (() -> Void)?
    @State private var isShowingOwnerActions = false

    private var author: String {
        if scope == .club && reaction.profileRestricted {
            return copy.clubMemberRestrictedFallback
        }
        if isViewer || scope == .yours {
            return copy.reactionsYou
        }
        if reaction.author?.profile == nil {
            return copy.clubMemberRestrictedFallback
        }
        return reaction.author?.profile?.displayName ?? copy.clubMemberFallback
    }

    private var isOwned: Bool { scope == .yours || isViewer }
    private var canManage: Bool { canMutateViewer && isOwned }
    private var canOpenOwnerActions: Bool {
        canManage && reaction.content != nil && !reaction.contentRestricted && (scope == .yours || !reaction.profileRestricted)
    }

    private var memberIdentityName: String {
        if scope == .club {
            if reaction.profileRestricted {
                return author
            }
            if let projectedName = reaction.author?.profile?.displayName,
               !projectedName.isEmpty {
                return projectedName
            }
            if isViewer {
                return viewerName ?? author
            }
            return author
        }
        return viewerName ?? author
    }

    private var memberIdentityID: String {
        reaction.profileRestricted ? "" : (reaction.author?.profile?.userId ?? "")
    }

    private var accent: BookclubAccent { BookclubAccent.forKey(memberIdentityName) }

    private var pageAccessibility: String {
        if let end = reaction.bookPageEnd {
            return copy.reactionsPageRange(reaction.bookPage, end)
        }
        return copy.reactionsPage(reaction.bookPage)
    }

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.zero) {
            if isOwned { Spacer(minLength: BookclubSpace.zero) }
            VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.s1) {
                if isOwned {
                    ownerStrip
                } else {
                    otherAuthorStrip
                }
                HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                    if isOwned { Spacer(minLength: BookclubSpace.zero) }
                    VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.micro) {
                        contentView
                    }
                    .frame(maxWidth: BookclubSpace.s6 * 12, alignment: isOwned ? .trailing : .leading)
                }
            }
            .padding(BookclubReactionsPageMetric.messageCardInset)
            .frame(maxWidth: BookclubSpace.s6 * 12, alignment: isOwned ? .trailing : .leading)
            .background(accent.messageFill)
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.reactionMessage, style: .continuous))
        }
        .frame(maxWidth: .infinity, alignment: isOwned ? .trailing : .leading)
        .padding(.vertical, BookclubSpace.s1)
        .accessibilityElement(children: .combine)
        .contentShape(Rectangle())
        .onTapGesture {
            guard canOpenOwnerActions else { return }
            isShowingOwnerActions = true
        }
        .accessibilityLabel("\(author), \(pageAccessibility)")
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
            if let onAudience {
                Button(copy.reactionsChangePrivacy, action: onAudience)
            }
            if scope == .club, let onHide {
                Button(copy.reactionsHide, action: onHide)
            }
            Button(copy.reactionsDeleteAction, role: .destructive, action: onDelete)
            Button(copy.bookCancel, role: .cancel) { }
        }
    }

    private var ownerStrip: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            Spacer(minLength: BookclubSpace.zero)
            Text(author)
                .bookclubText(.labelBold)
                .foregroundStyle(accent.ink)
                .fixedSize(horizontal: false, vertical: true)
            BookclubAvatar(
                name: memberIdentityName,
                id: memberIdentityID,
                preset: reaction.profileRestricted ? nil : (isOwned ? (viewerPreset ?? reaction.author?.profile?.avatarPreset) : reaction.author?.profile?.avatarPreset),
                size: BookclubSpace.avatarDefault
            )
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
    }

    private var otherAuthorStrip: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            BookclubAvatar(
                name: memberIdentityName,
                id: memberIdentityID,
                preset: reaction.profileRestricted ? nil : reaction.author?.profile?.avatarPreset,
                size: BookclubSpace.avatarDefault
            )
            Text(author)
                .bookclubText(.labelBold)
                .foregroundStyle(accent.ink)
                .frame(maxWidth: .infinity, alignment: .leading)
            if let onReport {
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

    @ViewBuilder
    private var contentView: some View {
        switch reaction.content {
        case let .text(text, emoji):
            VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.s1) {
                Text(text)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(accent.ink)
                    .multilineTextAlignment(isOwned ? .trailing : .leading)
                if let emoji {
                    Text(emoji).font(.system(size: BookclubIcon.lg))
                }
            }
        case let .emoji(emoji):
            Text(emoji)
                .font(.system(size: BookclubIcon.lg))
                .accessibilityLabel(copy.reactionsEmojiContent)
        case nil:
            Text(copy.reactionsContentRestricted)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(isOwned ? .trailing : .leading)
        }
    }
}
