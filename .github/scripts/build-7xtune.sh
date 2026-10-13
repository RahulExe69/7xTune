#!/usr/bin/env bash
set -euo pipefail

: "${BUILD_TYPE:?BUILD_TYPE is required}"
: "${SEVENXTUNE_VERSION_NAME:?SEVENXTUNE_VERSION_NAME is required}"
: "${GITHUB_RUN_NUMBER:?GITHUB_RUN_NUMBER is required}"
: "${GITHUB_SHA:?GITHUB_SHA is required}"
: "${GITHUB_WORKSPACE:?GITHUB_WORKSPACE is required}"

if [[ ! "${SEVENXTUNE_VERSION_NAME}" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "::error::Version must use MAJOR.MINOR.PATCH format, such as 14.0.0."
  exit 1
fi

if [[ "${BUILD_TYPE}" != "debug" && "${BUILD_TYPE}" != "release" ]]; then
  echo "::error::BUILD_TYPE must be debug or release."
  exit 1
fi

IFS="." read -r MAJOR_RAW MINOR_RAW PATCH_RAW <<< "${SEVENXTUNE_VERSION_NAME}"

# Encode MAJOR.MINOR.PATCH deterministically, matching Rock-Boys:
# 1.0.8 -> 1000008, 1.1.0 -> 1001000, 10.0.0 -> 10000000.
# Parse explicitly as base 10 so versions such as 1.08.0 cannot trigger
# Bash's leading-zero/octal arithmetic behavior.
if [[ "${#MAJOR_RAW}" -gt 4 || "${#MINOR_RAW}" -gt 3 || "${#PATCH_RAW}" -gt 3 ]]; then
  echo "::error::Version component is too large for the supported versionCode scheme."
  exit 1
fi
MAJOR=$((10#${MAJOR_RAW}))
MINOR=$((10#${MINOR_RAW}))
PATCH=$((10#${PATCH_RAW}))

if (( MINOR >= 1000 || PATCH >= 1000 )); then
  echo "::error::Minor and patch version components must each be below 1000."
  exit 1
fi

VERSION_CODE=$((MAJOR * 1000000 + MINOR * 1000 + PATCH))
if (( VERSION_CODE <= 0 || VERSION_CODE > 2100000000 )); then
  echo "::error::Calculated Android versionCode ${VERSION_CODE} is outside Android's supported range."
  exit 1
fi

export SEVENXTUNE_VERSION_CODE="${VERSION_CODE}"

SOURCE_TAG="7xtune-v${SEVENXTUNE_VERSION_NAME}"
if [[ "${BUILD_TYPE}" == "release" ]] && git rev-parse -q --verify "refs/tags/${SOURCE_TAG}" >/dev/null; then
  EXISTING_SOURCE_SHA="$(git rev-list -n 1 "${SOURCE_TAG}")"
  if [[ "${EXISTING_SOURCE_SHA}" != "${GITHUB_SHA}" ]]; then
    echo "::error::Release version ${SEVENXTUNE_VERSION_NAME} already has a source tag pointing to another commit. Choose a new version instead of reusing a released version."
    exit 1
  fi
fi

echo "Building 7xTune ${SEVENXTUNE_VERSION_NAME} (${BUILD_TYPE})"
echo "Android versionCode: ${SEVENXTUNE_VERSION_CODE}"

for required in ANDROID_KEYSTORE_BASE64 ANDROID_KEYSTORE_PASSWORD ANDROID_KEY_ALIAS ANDROID_KEY_PASSWORD; do
  if [[ -z "${!required:-}" ]]; then
    echo "::error::Missing signing secret: ${required}"
    exit 1
  fi
done

mkdir -p app/keystore artifacts
printf '%s' "${ANDROID_KEYSTORE_BASE64}" | base64 --decode > app/keystore/release.keystore
test -s app/keystore/release.keystore
chmod 600 app/keystore/release.keystore

export STORE_PASSWORD="${ANDROID_KEYSTORE_PASSWORD}"
export KEY_ALIAS="${ANDROID_KEY_ALIAS}"
export KEY_PASSWORD="${ANDROID_KEY_PASSWORD}"
export METROLIST_DEBUG_KEYSTORE_PATH="${GITHUB_WORKSPACE}/app/keystore/release.keystore"
export METROLIST_DEBUG_KEYSTORE_PASSWORD="${ANDROID_KEYSTORE_PASSWORD}"
export METROLIST_DEBUG_KEY_ALIAS="${ANDROID_KEY_ALIAS}"
export METROLIST_DEBUG_KEY_PASSWORD="${ANDROID_KEY_PASSWORD}"
export LASTFM_API_KEY="${LASTFM_API_KEY:-}"
export LASTFM_SECRET="${LASTFM_SECRET:-}"

if [[ "${BUILD_TYPE}" == "debug" ]]; then
  ./gradlew --console=plain --build-cache --configuration-cache --parallel assembleGmsDebug --warning-mode summary
  APK_SOURCE="$(find app/build/outputs/apk/gms/debug -maxdepth 1 -type f -name '*.apk' ! -name '*-androidTest*.apk' | head -n 1)"
  [[ -n "${APK_SOURCE}" ]] || { echo "::error::Debug APK was not generated."; exit 1; }
  APK_FILE="7xTune-v${SEVENXTUNE_VERSION_NAME}-debug.apk"
else
  ./gradlew --console=plain --build-cache --configuration-cache --parallel assembleGmsRelease --warning-mode summary
  APK_SOURCE="$(find app/build/outputs/apk/gms/release -type f -name '*.apk' ! -name '*-unsigned.apk' | head -n 1)"
  if [[ -z "${APK_SOURCE}" ]]; then
    echo "::error::Signed release APK was not generated."
    find app/build/outputs/apk/gms/release -maxdepth 2 -type f -name '*.apk' -print
    exit 1
  fi
  BUILD_TOOLS_DIR="$(find "${ANDROID_HOME}/build-tools" -maxdepth 1 -type d | sort -V | tail -n 1)"
  "${BUILD_TOOLS_DIR}/apksigner" verify --verbose "${APK_SOURCE}"
  "${BUILD_TOOLS_DIR}/apksigner" verify --print-certs "${APK_SOURCE}"
  APK_FILE="7xTune-v${SEVENXTUNE_VERSION_NAME}-release.apk"
fi

cp "${APK_SOURCE}" "artifacts/${APK_FILE}"
sha256sum "artifacts/${APK_FILE}" | tee "artifacts/${APK_FILE}.sha256"
echo "APK_FILE=${APK_FILE}" >> "${GITHUB_ENV}"

if [[ "${BUILD_TYPE}" == "release" ]]; then
  # Annotated source tags require an author identity on clean GitHub runners.
  # Configure it locally so the release can finish after the APK has built.
  git config user.name "github-actions[bot]"
  git config user.email "41898282+github-actions[bot]@users.noreply.github.com"

  : "${RELEASE_REPO_TOKEN:?RELEASE_REPO_TOKEN is required}"
  : "${GITHUB_TOKEN:?GITHUB_TOKEN is required}"
  export GH_TOKEN="${GITHUB_TOKEN}"

  TAG="v${SEVENXTUNE_VERSION_NAME}"
  TITLE="7xTune v${SEVENXTUNE_VERSION_NAME}"

  PREVIOUS_TAG="$(git tag --list '7xtune-v*' --sort=-version:refname | grep -Fxv "${SOURCE_TAG}" | head -n 1 || true)"
  if [[ -z "${PREVIOUS_TAG}" ]]; then
    PREVIOUS_TAG="$(git tag --list 'v[0-9]*' --sort=-version:refname | grep -E '^v[0-9]+\.[0-9]+\.[0-9]+$' | grep -Fxv "${TAG}" | head -n 1 || true)"
  fi

  python3 .github/scripts/generate-release-notes.py \
    "${SEVENXTUNE_VERSION_NAME}" "${PREVIOUS_TAG}" \
    artifacts/app-notes.md artifacts/technical-notes.md

  # Prefer GitHub's generated PR/commit changelog; use the local history-based
  # changelog if GitHub cannot generate one for the selected tag range.
  if [[ -n "${PREVIOUS_TAG}" ]]; then
    GENERATED_JSON="$(GH_TOKEN="${GITHUB_TOKEN}" gh api --method POST \
      "repos/${GITHUB_REPOSITORY}/releases/generate-notes" \
      -f tag_name="${TAG}" -f target_commitish="${GITHUB_SHA}" \
      -f previous_tag_name="${PREVIOUS_TAG}" 2>/dev/null || true)"
  else
    GENERATED_JSON="$(GH_TOKEN="${GITHUB_TOKEN}" gh api --method POST \
      "repos/${GITHUB_REPOSITORY}/releases/generate-notes" \
      -f tag_name="${TAG}" -f target_commitish="${GITHUB_SHA}" 2>/dev/null || true)"
  fi
  TECHNICAL_NOTES="$(printf '%s' "${GENERATED_JSON}" | jq -r '.body // empty' 2>/dev/null || true)"
  if [[ -z "${TECHNICAL_NOTES}" ]]; then
    TECHNICAL_NOTES="$(cat artifacts/technical-notes.md)"
  fi

  APP_NOTES="$(cat artifacts/app-notes.md)"
  if [[ -n "${RELEASE_NOTES:-}" ]]; then
    APP_NOTES="${APP_NOTES}

### Additional notes
${RELEASE_NOTES}"
  fi

  {
    echo "## What's new in 7xTune"
    echo
    echo "<!-- 7XTUNE_APP_NOTES_START -->"
    printf '%s\n' "${APP_NOTES}"
    echo "<!-- 7XTUNE_APP_NOTES_END -->"
    echo
    echo "## Developer changelog"
    echo
    printf '%s\n' "${TECHNICAL_NOTES}"
  } > artifacts/github-release-notes.md

  export GH_TOKEN="${RELEASE_REPO_TOKEN}"
  if gh release view "${TAG}" --repo "RahulExe69/7xTune-Release" >/dev/null 2>&1; then
    gh release upload "${TAG}" "artifacts/${APK_FILE}" --repo "RahulExe69/7xTune-Release" --clobber
    gh release edit "${TAG}" --repo "RahulExe69/7xTune-Release" --title "${TITLE}" --notes-file artifacts/github-release-notes.md --latest
  else
    gh release create "${TAG}" "artifacts/${APK_FILE}" \
      --repo "RahulExe69/7xTune-Release" --target main --title "${TITLE}" \
      --notes-file artifacts/github-release-notes.md --latest
  fi

  # Record the exact source commit for the next release's change comparison.
  # Do not move an existing tag: release versions are immutable.
  export GH_TOKEN="${GITHUB_TOKEN}"
  if ! git rev-parse -q --verify "refs/tags/${SOURCE_TAG}" >/dev/null; then
    git tag -a "${SOURCE_TAG}" "${GITHUB_SHA}" -m "7xTune v${SEVENXTUNE_VERSION_NAME} source"
    git push origin "${SOURCE_TAG}"
  fi

  {
    echo "## 7xTune build"
    echo
    echo "- Channel: release"
    echo "- Version: ${SEVENXTUNE_VERSION_NAME}"
    echo "- Android versionCode: ${SEVENXTUNE_VERSION_CODE}"
    echo "- APK: ${APK_FILE}"
    echo "- Distribution: RahulExe69/7xTune-Release"
    echo "- Source comparison: ${PREVIOUS_TAG:-first 80 commits}"
    echo "- App ID: com.sevenx.tune"
  } >> "${GITHUB_STEP_SUMMARY}"
else
  : "${GITHUB_TOKEN:?GITHUB_TOKEN is required}"
  export GH_TOKEN="${GITHUB_TOKEN}"

  TAG="debug-v${SEVENXTUNE_VERSION_NAME}-run-${GITHUB_RUN_NUMBER}"
  TITLE="7xTune Debug v${SEVENXTUNE_VERSION_NAME} (run ${GITHUB_RUN_NUMBER})"
  NOTES="Private Debug build for testing only.

- App ID: com.sevenx.tune.debug
- Android versionCode: ${SEVENXTUNE_VERSION_CODE}
- Not a production release; production force updates are disabled."

  gh release create "${TAG}" \
    "artifacts/${APK_FILE}" \
    "artifacts/${APK_FILE}.sha256" \
    --repo "${GITHUB_REPOSITORY}" \
    --target "${GITHUB_SHA}" \
    --title "${TITLE}" \
    --notes "${NOTES}" \
    --prerelease

  APK_URL="https://github.com/${GITHUB_REPOSITORY}/releases/download/${TAG}/${APK_FILE}"

  {
    echo "## 7xTune build"
    echo
    echo "- Channel: debug"
    echo "- Version: ${SEVENXTUNE_VERSION_NAME}"
    echo "- Android versionCode: ${SEVENXTUNE_VERSION_CODE}"
    echo "- APK: ${APK_FILE}"
    echo "- Distribution: private Debug release in ${GITHUB_REPOSITORY}"
    echo "- Direct APK: ${APK_URL}"
    echo "- App ID: com.sevenx.tune.debug"
    echo "- Production updater: disabled"
  } >> "${GITHUB_STEP_SUMMARY}"
fi
