import Foundation
import SwiftUI

struct PageReactionRowView: View {
    let reaction: APIPageReaction
    let copy: BookclubCopy
    let scope: ReactionsScope
    let isViewer: Bool
    let viewerName: String?
    let viewerImage: String?
    let canMutateViewer: Bool
    let loadMedia: ((APIPageReaction) async throws -> Data)?
    let onDelete: () -> Void
    let onAudience: (() -> Void)?
    let onHide: (() -> Void)?
    let onReport: (() -> Void)?
    @State private var mediaData: Data?
    @State private var mediaLoadFailed = false
    @State private var isShowingOwnerActions = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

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
        .task(id: reaction.reactionId) {
            guard isMedia, let loadMedia else { return }
            do {
                mediaData = try await loadMedia(reaction)
            } catch is CancellationError {
                return
            } catch {
                mediaLoadFailed = true
            }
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
                remoteImage: reaction.profileRestricted ? nil : (isOwned ? (viewerImage?.bookclubImage ?? reaction.author?.profile?.image?.bookclubImage) : reaction.author?.profile?.image?.bookclubImage),
                remoteURL: reaction.profileRestricted ? nil : (isOwned ? (viewerImage?.bookclubImageURL ?? reaction.author?.profile?.image?.bookclubImageURL) : reaction.author?.profile?.image?.bookclubImageURL),
                name: memberIdentityName,
                size: BookclubSpace.avatarDefault
            )
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
    }

    private var otherAuthorStrip: some View {
        HStack(spacing: BookclubSpace.stackSm) {
            BookclubAvatar(
                remoteImage: reaction.profileRestricted ? nil : reaction.author?.profile?.image?.bookclubImage,
                remoteURL: reaction.profileRestricted ? nil : reaction.author?.profile?.image?.bookclubImageURL,
                name: memberIdentityName,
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

    private var isMedia: Bool {
        if case .image = reaction.content { return true }
        if case .gif = reaction.content { return true }
        return false
    }

    @ViewBuilder
    private var contentView: some View {
        switch reaction.content {
        case let .text(text):
            Text(text)
                .bookclubText(.bodyLg)
                .foregroundStyle(accent.ink)
                .multilineTextAlignment(isOwned ? .trailing : .leading)
        case let .emoji(emoji):
            Text(emoji)
                .font(.system(size: BookclubIcon.lg))
                .accessibilityLabel(copy.reactionsEmojiContent)
        case let .image(_, altText, caption):
            mediaContent(altText: altText, caption: caption, animated: false)
        case let .gif(_, altText, caption):
            mediaContent(altText: altText, caption: caption, animated: !reduceMotion)
        case nil:
            Text(copy.reactionsContentRestricted)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(isOwned ? .trailing : .leading)
        }
    }

    @ViewBuilder
    private func mediaContent(altText: String, caption: String?, animated: Bool) -> some View {
        VStack(alignment: isOwned ? .trailing : .leading, spacing: BookclubSpace.s1) {
            if let mediaData {
                PageReactionMediaView(data: mediaData, animated: animated)
                    .frame(maxWidth: .infinity, minHeight: 80, maxHeight: BookclubSpace.s6 * 8, alignment: isOwned ? .trailing : .leading)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                    .accessibilityLabel(altText)
            } else if mediaLoadFailed {
                Label(altText, systemImage: "photo.badge.exclamationmark")
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            } else {
                BookclubSkeletonLine(.bodyLg, width: BookclubSpace.s6 * 3)
                    .accessibilityLabel(copy.reactionsMediaLoading)
            }
            if let caption, !caption.isEmpty {
                Text(caption)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(accent.ink)
                    .multilineTextAlignment(isOwned ? .trailing : .leading)
            }
        }
    }

}
