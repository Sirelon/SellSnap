#!/bin/sh
# Copies the untracked inputs into public/: app screens, icon, font, music.
# App screens come from store/captures (made by the sellsnap-screenshots skill, not in git).
# Usage: ./scripts/prepare-assets.sh [lang]   (default: uk)
set -e
cd "$(dirname "$0")/.."
ROOT=../..
CAP="$ROOT/store/captures/iphone/${1:-uk}"
mkdir -p public/audio
for s in new_listing ai_writing listing_ready published; do
  cp "$CAP/${s}_light.png" public/
done
cp "$ROOT/brand/app-icons/seller-icon-master.png" public/icon.png
cp "$ROOT/composeApp/src/commonMain/composeResources/font/manrope_variable.ttf" public/manrope.ttf
# Mixkit track shipped inside the video-shotcraft skill. Not committed: the licence lets us use
# it inside videos, not republish the file.
cp "$HOME/.claude/skills/video-shotcraft/assets/audio/bgm/house-vibez.mp3" public/audio/music.mp3
echo "assets ready"
