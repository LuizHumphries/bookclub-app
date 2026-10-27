# Community Notes (Android)

See [the shared parity contract](community-notes.md) for the source pairs and public inputs.

`feature/communitynotes` now mirrors the iOS feature's root hosts, `models`, `state`, and six
`components` files. It consumes typed BookSearch and ClubContract services. Community Notes
no longer reads BookclubUiState, receives BookclubActions, or stores its pager in SessionViewModel.

The Android-specific pieces in the host are native sheet presentation and dismissal preferences;
the row's native drawing modifier implements the SwiftUI text mask in place. These adapters carry
no feature policy or network ownership.
