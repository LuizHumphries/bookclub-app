# LibraryImport parity contract (iOS authoritative, Phase 2.13)

Every shared file below has the same stem, component/type, public input names, responsibilities
and folder slot. Services/stores use native concurrency; leaves receive values and callbacks.
No visual-only acceptance.

| iOS source | Required Android source | Status |
| --- | --- | --- |
| `app-ios/Bookclub/Features/LibraryImport/Components/LibraryImportBookResolver.swift` | `feature/libraryimport/components/LibraryImportBookResolver.kt` | paired |
| `app-ios/Bookclub/Features/LibraryImport/Components/LibraryImportProgressCard.swift` | `feature/libraryimport/components/LibraryImportProgressCard.kt` | paired |
| `app-ios/Bookclub/Features/LibraryImport/Components/LibraryImportReviewRow.swift` | `feature/libraryimport/components/LibraryImportReviewRow.kt` | paired |
| `app-ios/Bookclub/Features/LibraryImport/Models/LibraryImportSnapshot.swift` | `feature/libraryimport/models/LibraryImportSnapshot.kt` | paired |
| `app-ios/Bookclub/Features/LibraryImport/Services/LibraryImportService.swift` | `feature/libraryimport/services/LibraryImportService.kt` | paired |
| `app-ios/Bookclub/Features/LibraryImport/Store/LibraryImportStore.swift` | `feature/libraryimport/store/LibraryImportStore.kt` | paired |
| `app-ios/Bookclub/Features/LibraryImport/Views/LibraryImportView.swift` | `feature/libraryimport/views/LibraryImportView.kt` | paired |

```parity
ios: Features/LibraryImport
android: feature/libraryimport
LibraryImportBookResolver <-> LibraryImportBookResolver
LibraryImportProgressCard <-> LibraryImportProgressCard
LibraryImportReviewRow <-> LibraryImportReviewRow
LibraryImportSnapshot <-> LibraryImportSnapshot
LibraryImportService <-> LibraryImportService
LibraryImportStore <-> LibraryImportStore
LibraryImportView <-> LibraryImportView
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

The native document providers expose different URI and security-scope lifetimes. Android reads one
selected `content://` URI through `ContentResolver`, bounds the read at 4 MiB + 1, and does not
persist URI permissions or the source file. iOS opens and releases its security-scoped URL. The
filename, selected bytes, attempts, upload/resolve behavior, and visible states remain paired.
The native chooser adapters are `UIDocumentPickerViewController` on iOS and
`ActivityResultContracts.OpenDocument` on Android. Store tests pair
`app-ios/BookclubTests/LibraryImportTests/LibraryImportStoreTests.swift` with
`app-android/app/src/test/java/com/bookclub/app/feature/libraryimport/LibraryImportStoreTests.kt`.
Android-only runtime tests cover its HTTP 429 same-byte retry boundary in
`app-android/app/src/androidTest/java/com/bookclub/app/feature/libraryimport/LibraryImportRateLimitAndroidRuntimeTest.kt` and one restore per
entry/resume through the actual screen and host lifecycle in
`app-android/app/src/androidTest/java/com/bookclub/app/feature/libraryimport/LibraryImportViewLifecycleAndroidRuntimeTest.kt`.

### Native screen lifecycle mapping

iOS performs one restore from `.task`, refreshes on a later active `scenePhase`, and stops polling
and cancels a pending picker attempt on disappearance. Android observes the host `Lifecycle` from
`DisposableEffect`: `LifecycleRegistry` catches a newly added observer up to the current started
state and dispatches `ON_START`, so the observer is the single entry/resume owner for `restore()`;
there is no separate `currentState` replay. `restore()` uses one status read for an in-memory
snapshot or account-scoped saved ID. `ON_STOP` and effect disposal both stop visibility/polling;
disposal removes the observer and cancels the pending attempt. The installed AndroidX Lifecycle
2.10.0 implementation was inspected: `addObserver` advances an observer from `INITIALIZED` via
`Event.upFrom` until it reaches the registry's target state. This is the platform lifecycle adapter,
not a divergence in polling or restore behavior. Resolver dismissal clears search results and
invalidates an in-flight search on both Cancel and successful selection, matching iOS sheet
`onDismiss` behavior.

Owner-job 404 removes the account recovery ID and clears rows, paging/loading/failure state and
resolver search on both platforms. Row/search request generations prevent responses for that
removed job from republishing. Paired store regressions hold both responses across the 404.

After a committed imported-row count, goal and already-loaded insight refreshes run independently
of Library reload success, within the accepted session. Returning the Library result still keeps
reconciliation retryable when the Library read fails. The Android native session-owner regression
checks actual returned goal data plus recovery on an unchanged import count.

Resolver selection-driven dismissal clears search just like iOS sheet `onDismiss`. The shared
native import flow backgrounds and warm-resumes (`stopApp: false`) before resolving/skipping.
