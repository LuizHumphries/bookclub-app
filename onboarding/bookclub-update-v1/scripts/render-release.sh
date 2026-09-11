#!/bin/sh
set -eu

# This is the single release-artifact entry point. It renders the twelve still compositions,
# copies them into Remotion's public tree so the video can consume the exact same bytes, syncs
# both native bundles, verifies their hashes, and only then renders the two preview videos.
#
# The stills are transparent PNGs on purpose: the native modal paints its own surface behind the
# art, so one set of bytes fuses with the card in light and dark themes alike.

PROJECT_ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/../../.." && pwd)
ONBOARDING_ROOT="$PROJECT_ROOT/onboarding/bookclub-update-v1"
OUTPUT_ROOT="$ONBOARDING_ROOT/out/artwork"
PUBLIC_ROOT="$ONBOARDING_ROOT/public/artwork"
ANDROID_ROOT="$PROJECT_ROOT/app-android/app/src/main/res/drawable-nodpi"
IOS_ROOT="$PROJECT_ROOT/app-ios/Bookclub/Resources/Assets.xcassets"

STEPS="1 2 3 4 5"
LOCALES="en:En:en-US:en_us pt:Pt:pt-BR:pt_br"

cd "$ONBOARDING_ROOT"
mkdir -p "$OUTPUT_ROOT" "$PUBLIC_ROOT" "$ANDROID_ROOT"

verify_match() {
  source="$1"
  target="$2"
  source_hash=$(shasum -a 256 "$source" | awk '{print $1}')
  target_hash=$(shasum -a 256 "$target" | awk '{print $1}')
  if [ "$source_hash" != "$target_hash" ]; then
    echo "hash mismatch: $source != $target" >&2
    exit 1
  fi
}

for locale in $LOCALES; do
  short=$(echo "$locale" | cut -d: -f1)
  suffix=$(echo "$locale" | cut -d: -f2)
  tag=$(echo "$locale" | cut -d: -f3)
  android_tag=$(echo "$locale" | cut -d: -f4)

  for step in $STEPS; do
    composition="BookclubUpdatePage${step}${suffix}"
    filename="step${step}-${short}.png"
    ios_name="bookclub-update-v1-step${step}-${tag}"
    ios_path="${ios_name}.imageset/${ios_name}.png"
    android_filename="bookclub_update_v1_step${step}_${android_tag}.png"

    npx remotion still src/index.ts "$composition" "out/artwork/$filename" --image-format=png
    cp "out/artwork/$filename" "$PUBLIC_ROOT/$filename"
    cp "out/artwork/$filename" "$ANDROID_ROOT/$android_filename"
    mkdir -p "$IOS_ROOT/${ios_name}.imageset"
    cp "out/artwork/$filename" "$IOS_ROOT/$ios_path"

    verify_match "out/artwork/$filename" "$PUBLIC_ROOT/$filename"
    verify_match "out/artwork/$filename" "$ANDROID_ROOT/$android_filename"
    verify_match "out/artwork/$filename" "$IOS_ROOT/$ios_path"
  done
done

npm run render:all
