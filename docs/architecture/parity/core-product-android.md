# Core product models (Android)

`core/product/ProductModels.kt` (1268 lines), `ReactionsModels.kt` (516) and `PageReactionService.kt` (617) are split by feature into `core/product/<feature>/` subpackages: `userbook`, `catalog`, `changelog`, `streak`, `badges`, `clubs`, `safety`, `communitynotes`, `library`, `sharedreading` and `reactions` (68 new files, one type or small type family per file). verify_split (`--ignore-visibility`): 0 removed, 0 added.

`ProductRepository` stays one 1.3k-line class (it cannot be split verbatim); only `ProductPaginationException`, `ReadingTransition`, `MembershipMutation` and `ClubBookMutation` moved to their own files in `core/product/`. The class imports the subpackages with wildcard imports to keep the size baseline from growing.

Parity references to the old files now read the `reactions` and `streak` subpackages (new `read_android_core_product`), and the badges scenario evidence points at `core/product/badges/BadgesResponse.kt`. No behavior, serialization, copy or API change.
