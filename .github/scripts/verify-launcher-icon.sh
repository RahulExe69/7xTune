#!/usr/bin/env bash
set -euo pipefail

source_icon="assets/brand/7xtune-app-icon.png"
launcher_icon="app/src/main/res/drawable-nodpi/ic_launcher_brand.png"

if [[ ! -f "$source_icon" || ! -f "$launcher_icon" ]]; then
  echo "::error::Approved 7xTune icon or Android launcher drawable is missing."
  exit 1
fi

if ! cmp -s "$source_icon" "$launcher_icon"; then
  echo "::error::Android launcher drawable differs from assets/brand/7xtune-app-icon.png."
  echo "Copy the approved source asset byte-for-byte; do not redraw or substitute it."
  exit 1
fi

resource_roots=(
  app/src/main/res/mipmap-anydpi-v26
  app/src/main/res/mipmap-anydpi-v31
  app/src/debug/res/mipmap-anydpi-v26
  app/src/debug/res/mipmap-anydpi-v31
)

checked=0
for root in "${resource_roots[@]}"; do
  [[ -d "$root" ]] || continue
  while IFS= read -r -d '' xml; do
    if ! grep -Eq '<foreground android:drawable="@drawable/ic_launcher_brand"' "$xml"; then
      echo "::error file=$xml::Launcher foreground does not reference the approved 7xTune icon."
      exit 1
    fi
    checked=$((checked + 1))
  done < <(find "$root" -maxdepth 1 -type f -name 'ic_launcher*.xml' -print0)
done

if [[ "$checked" -eq 0 ]]; then
  echo "::error::No adaptive launcher resources were checked."
  exit 1
fi

icon_sha="$(sha256sum "$source_icon" | cut -d ' ' -f 1)"
echo "Verified approved 7xTune launcher icon: $icon_sha"
echo "Verified $checked adaptive launcher resource files."

if [[ -n "${GITHUB_STEP_SUMMARY:-}" ]]; then
  {
    echo "### Launcher icon verification"
    echo "- Source: `$source_icon`"
    echo "- Android drawable: `$launcher_icon` (byte-identical)"
    echo "- SHA-256: `$icon_sha`"
    echo "- Adaptive launcher XML files checked: $checked"
    echo "- Source commit: `$GITHUB_SHA`"
  } >> "$GITHUB_STEP_SUMMARY"
fi
