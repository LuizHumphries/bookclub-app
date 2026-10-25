# LibraryImport parity contract (iOS authoritative, Phase 2.12)

Android implementation is **pending Phase 2.13**. Every shared file below must have the same
stem, component/type, public input names, responsibilities and folder slot. Services/stores
use native concurrency; leaves receive values and callbacks. No visual-only acceptance.

| iOS source | Required Android source | Status |
| --- | --- | --- |
| `app-ios/Bookclub/Features/LibraryImport/Components/LibraryImportBookResolver.swift` | `feature/libraryimport/components/LibraryImportBookResolver.kt` | pending |
| `app-ios/Bookclub/Features/LibraryImport/Components/LibraryImportProgressCard.swift` | `feature/libraryimport/components/LibraryImportProgressCard.kt` | pending |
| `app-ios/Bookclub/Features/LibraryImport/Components/LibraryImportReviewRow.swift` | `feature/libraryimport/components/LibraryImportReviewRow.kt` | pending |
| `app-ios/Bookclub/Features/LibraryImport/Models/LibraryImportSnapshot.swift` | `feature/libraryimport/models/LibraryImportSnapshot.kt` | pending |
| `app-ios/Bookclub/Features/LibraryImport/Services/LibraryImportService.swift` | `feature/libraryimport/services/LibraryImportService.kt` | pending |
| `app-ios/Bookclub/Features/LibraryImport/Store/LibraryImportStore.swift` | `feature/libraryimport/store/LibraryImportStore.kt` | pending |
| `app-ios/Bookclub/Features/LibraryImport/Views/LibraryImportView.swift` | `feature/libraryimport/views/LibraryImportView.kt` | pending |

```parity
ios: Features/LibraryImport
android: feature/libraryimport
pending: LibraryImportBookResolver <-> LibraryImportBookResolver - Phase 2.13 Android implementation pending
pending: LibraryImportProgressCard <-> LibraryImportProgressCard - Phase 2.13 Android implementation pending
pending: LibraryImportReviewRow <-> LibraryImportReviewRow - Phase 2.13 Android implementation pending
pending: LibraryImportSnapshot <-> LibraryImportSnapshot - Phase 2.13 Android implementation pending
pending: LibraryImportService <-> LibraryImportService - Phase 2.13 Android implementation pending
pending: LibraryImportStore <-> LibraryImportStore - Phase 2.13 Android implementation pending
pending: LibraryImportView <-> LibraryImportView - Phase 2.13 Android implementation pending
```

## Public component inputs (exact names and order)

```swift
// Components/LibraryImportBookResolver.swift
let row: LibraryImportRow
let results: [BookSearchItem]
let isSearching: Bool
let searchFailed: Bool
let isResolving: Bool
let copy: BookclubCopy
let onSearch: (String) -> Void
let onSelect: (BookSearchItem) -> Void
let onCancel: () -> Void
// Components/LibraryImportProgressCard.swift
let snapshot: LibraryImportSnapshot
let isRefreshing: Bool
let errorMessage: String?
let copy: BookclubCopy
let onRefresh: () -> Void
// Components/LibraryImportReviewRow.swift
let row: LibraryImportRow
let isWorking: Bool
let copy: BookclubCopy
let onResolve: () -> Void
let onSkip: () -> Void
// Views/LibraryImportView.swift
let store: LibraryImportStore
```

## Observable behavior

Account row follows Retrospectiva after Profile/before Security; hidden unless API flag true.
Order: guidance, native file action, progress/error, explicit identical-byte retry, unmatched
rows in server order, rows retry, Show more. Match every tag/copy key from Swift sources.
System picker captures account/session/attempt before presentation; bounded 4MiB+1 read with
security scope released. Original stays intact. No CSV/row/URL/bookmark persistence or logging.
Only last import ID is stored per account. 503 has no ID; retry upload requires explicit action.
Visible queued/processing jobs poll; background/navigation/session loss cancels polling.
Progress/counts/status are server facts. Refresh library/goals/loaded insights whenever accepted
importedRows increases, including partial needs_review. No synthetic streak/badge events.
Serialize uploads/refresh/row actions. Resolve opens provider search with debounce; selecting
source/externalId calls PATCH, Skip calls PATCH, then reload unmatched page1 after either.
Shrinking offset pages never continue from a pre-action cursor. All private completions are
fenced by session and request generation. Native picker is the only picker flow branch.

An authoritative account DELETE204 invokes a narrow captured-account cleanup before local
identity is discarded. Only that account's last import ID is removed; failure and ordinary logout
retain it. `onLibraryChanged` returns success, and the store remembers the last successfully
reconciled imported count so an unchanged progress refresh can retry canonical Library failure.
A different job clears rows, pagination and search before its first row request.

Final tags supersede preparation-only spellings: picker `library-import.choose-file`, progress
facts `library-import.status`/`.counts`, row title `.row.<id>` with separate `.resolve`/`.skip`,
resolver field `.resolver.query` and result button `.resolver.result.<id>`. Native Cancel is the
standard localized toolbar action. Avoid a SwiftUI container ID that masks descendant actions.
DTO names are `LibraryImportSnapshot`, `LibraryImportRow`, `LibraryImportRowsPage`,
`LibraryImportRowAction`. Use `libraryImportTitle` for the Account action; no unused alias key.
