import SwiftUI

extension ClubBookPickerView {
    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                Text(addingPastRead ? copy.clubAddPastReadTitle : copy.clubAddBookTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                if let errorMessage,
                   clubBookPolicy?.isAtCapacity != true {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                if canAddPastRead {
                    ClubBookCollectionTabs(
                        selected: addingPastRead ? .pastRead : .toRead,
                        copy: copy,
                        onSelect: { addingPastRead = $0 == .pastRead }
                    )
                    .disabled(addingID != nil)
                }

                // Capacity applies only to future books. The plus entry point opens here;
                // readers can switch to Lidos to import an already-finished book.
                if clubBookPolicy?.isAtCapacity == true, !addingPastRead {
                    ClubBookLimitExplanation(copy: copy)
                }

                if !addingPastRead && clubBookPolicy?.isAtCapacity == true {
                    BookclubNotice(
                        text: errorMessage ?? copy.clubBookFull,
                        isError: true
                    )
                } else if addingPastRead || canAddClubBook {
                    if clubBookPolicy?.isAtCapacity == true, let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                    }

                    ClubBookPickerSearchSection(
                        copy: copy,
                        isPastRead: addingPastRead,
                        term: $term,
                        results: results,
                        isSearching: isSearching,
                        hasSearched: hasSearched,
                        knownBookIDs: knownBookIDs,
                        knownExternalBookIDs: knownExternalBookIDs,
                        addingID: addingID,
                        onSearch: search,
                        onAdd: { item in Task { await add(item) } },
                        onDetails: { detailItem = $0 }
                    )
                } else if errorMessage == nil {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }
            }
            .navigationTitle(addingPastRead ? copy.clubAddPastReadTitle : copy.clubAddBookTitle)
            .navigationBarTitleDisplayMode(.inline)
            .modifier(ClubBookPickerDetailDestination(detailItem: $detailItem, model: detailModel))
            .toolbar {
                ClubBookPickerToolbar(copy: copy, onCancel: { dismiss() })
            }
        }
        .bookclubSheet([.medium, .large])
        .modifier(ClubBookPickerSheets(
            clubID: clubID,
            service: service,
            copy: copy,
            pastReadSetupItem: $pastReadSetupItem,
            errorMessage: $errorMessage,
            onSubmitPastRead: { item, memberCompletion, notReadMembershipIDs, readOn in
                await submitPastRead(
                    item,
                    memberCompletion: memberCompletion,
                    notReadMembershipIDs: notReadMembershipIDs,
                    readOn: readOn
                )
            }
        ))
        .onAppear {
            if let previewPastRead {
                addingPastRead = previewPastRead
            }
            if !previewResults.isEmpty {
                results = previewResults
                hasSearched = true
            }
        }
        .onDisappear { cancelSearch() }
    }
}
