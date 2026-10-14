# Club books controllers (Android)

`SessionViewModel` stays a facade; the former 554-line `ClubBooksController` is split in `feature/clubs`. `ClubBooksControllers` is the composition root the ViewModel builds once.

| Type | Owns |
| --- | --- |
| `ClubBooksController` | add Club book, picker search term and submit, `mutateClubBook`, finish, extend grace, delete, search job, generation and gate |
| `ClubPastReadController` | past-read add (with draft), review resolution, past-read import confirmation, imported reading record confirmation |
| `ClubBookPickerFence` | the in-flight picker mutation generation and intent shared by both add flows (not a controller; injected) |

- Members moved verbatim with the same names; the only text changes are the `pickerFence.` qualification and `private` to `internal` on the fence members.
- Sheet, product, club, badge and past-read loading, club state, mutation and failure helpers, the accepted-mutation refresh and `replaceClubBook` reach the controllers through `ClubBooksHost`.
- The ViewModel keeps one-line delegates, so the public API and the single `BookclubUiState` flow are unchanged.
