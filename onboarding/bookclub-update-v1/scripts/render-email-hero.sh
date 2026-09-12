#!/bin/sh
set -eu

PROJECT_ROOT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$PROJECT_ROOT"

RAW_OUTPUT="$PROJECT_ROOT/out/.bookclub-update-email-hero-raw.gif"
FINAL_OUTPUT="$PROJECT_ROOT/out/bookclub-update-email-hero.gif"
mkdir -p "$PROJECT_ROOT/out"
trap 'rm -f "$RAW_OUTPUT"' EXIT INT TERM

REMOTION_CODEC=gif npx remotion render src/index.ts BookclubEmailHero "$RAW_OUTPUT" --codec=gif --overwrite

FFMPEG_ROOT=""
for candidate in "$PROJECT_ROOT"/node_modules/@remotion/compositor-*/ffmpeg; do
  if [ -x "$candidate" ]; then
    FFMPEG_ROOT=$(dirname "$candidate")
    break
  fi
done

if [ -z "$FFMPEG_ROOT" ]; then
  echo "Could not locate the bundled Remotion ffmpeg binary." >&2
  exit 1
fi

if [ "$(uname -s)" = "Darwin" ]; then
  DYLD_LIBRARY_PATH="$FFMPEG_ROOT${DYLD_LIBRARY_PATH:+:$DYLD_LIBRARY_PATH}"
  export DYLD_LIBRARY_PATH
else
  LD_LIBRARY_PATH="$FFMPEG_ROOT${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
  export LD_LIBRARY_PATH
fi

"$FFMPEG_ROOT/ffmpeg" -y \
  -i "$RAW_OUTPUT" \
  -filter_complex '[0:v]split[s0][s1];[s0]palettegen=max_colors=64:stats_mode=diff[p];[s1][p]paletteuse=dither=bayer:bayer_scale=3:diff_mode=rectangle' \
  -loop 0 \
  "$FINAL_OUTPUT"
