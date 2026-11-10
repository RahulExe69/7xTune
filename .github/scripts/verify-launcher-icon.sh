#!/usr/bin/env bash
set -euo pipefail

source_icon="assets/brand/7xtune-app-icon.png"
launcher_dir="app/src/main/res/mipmap-nodpi"
launcher_icons=(
  "$launcher_dir/ic_launcher.png"
  "$launcher_dir/ic_launcher_round.png"
  "$launcher_dir/ic_launcher_static.png"
  "$launcher_dir/ic_launcher_static_round.png"
)

[[ -f "$source_icon" ]] || { echo "::error::Approved 7xTune icon is missing."; exit 1; }
for icon in "${launcher_icons[@]}"; do
  [[ -f "$icon" ]] || { echo "::error::Launcher bitmap missing: $icon"; exit 1; }
  if ! cmp -s "$source_icon" "$icon"; then
    echo "::error file=$icon::Launcher bitmap differs from the approved 7xTune icon."
    exit 1
  fi
done

# The app should use the exact raster asset, not an adaptive/vector resource
# that scales, crops, or redraws the approved full artwork.
if find app/src/main/res app/src/debug/res -type f \
  \( -path '*/mipmap-anydpi-v26/ic_launcher*.xml' -o -path '*/mipmap-anydpi-v31/ic_launcher*.xml' \) \
  -print -quit | grep -q .; then
  echo "::error::Legacy adaptive launcher XML found; use the approved raster launcher bitmaps."
  exit 1
fi

icon_sha="$(sha256sum "$source_icon" | cut -d ' ' -f 1)"
echo "Verified all launcher bitmaps match the approved source: $icon_sha"
if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  {
    printf '%s\n' "### Launcher icon verification"
    printf '%s\n' "- Source: $source_icon"
    printf '%s\n' "- Main, round, and static launcher bitmap resources are byte-identical to the approved artwork."
    printf '%s\n' "- SHA-256: $icon_sha"
    printf '%s\n' "- Source commit: $GITHUB_SHA"
  } >> "$GITHUB_STEP_SUMMARY"
fi
