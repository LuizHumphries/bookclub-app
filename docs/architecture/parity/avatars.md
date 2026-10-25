# Avatars parity manifest

Preset avatars (2.5B on iOS, ported to Android in 2.5C). An account or a Club stores one of 24 preset
keys (`book-01`..`book-24`) or none, which renders initials. There are no photo uploads, crops or image
caches on either platform. The Android drawables are `res/drawable/avatar_book_01..24.xml`; the iOS
art lives in the asset catalog under the same names.

`AvatarPresetPicker` exposes the test tags `avatar-preset.picker`, `avatar-preset.<key>` and
`avatar-preset.initials`. The account profile row carries `account.avatar.change`. `BookclubAvatar`
(`name`, `id`, `preset`, `size`) is the shared renderer in `ui/components` on Android and
`Components` on iOS. `AccountAvatarSheet` lives in the account feature and `ClubAvatarPicker` in
`clubs/create`; both are covered in their feature manifests.

```parity
ios: Core/Avatar
android: core/avatar
AvatarPreset <-> AvatarPreset
AvatarPresetPicker <-> AvatarPresetPicker
```
