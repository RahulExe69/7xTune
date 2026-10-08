# Building 7xTune

This guide records the intended build process. CI configuration can change, so treat the repository workflow as the source of truth when commands or inputs differ.

## Prerequisites

- Git
- JDK 21
- Android SDK components required by the project's Gradle/Android Gradle Plugin configuration
- Network access to download Gradle and dependencies on the first build

Use the Gradle wrapper included in the repository (`./gradlew`) rather than installing an unrelated Gradle version globally.

## Get the source

```bash
git clone https://github.com/RahulExe69/7xTune.git
cd 7xTune
```

For a private repository, GitHub authentication is required. Do not put access tokens in the clone URL or commit them to files.

## Local build commands

On Linux/macOS:

```bash
chmod +x ./gradlew
./gradlew --version
./gradlew tasks
./gradlew assembleGmsDebug
```

On Windows PowerShell, use `.gradlew.bat` instead of `./gradlew`.

Useful additional checks, depending on the tasks available in this checkout:

```bash
./gradlew test
./gradlew lint
```

Run the relevant tests and tasks available in the project; not every task is guaranteed to exist for every module or variant. Fix or document failures rather than assuming a command succeeded.

## GitHub Actions APK workflow

The workflow is `.github/workflows/build.yml` and is manually triggered through the repository's **Actions** tab.

Inputs currently defined by the workflow:

- **Build type:** `debug`, `release`, or `both`.
- **Version name:** must use `MAJOR.MINOR.PATCH`, such as `1.0.10`.

The workflow builds the GMS variant. A debug build can be produced without release-signing secrets. A signed release build requires the configured keystore and signing secrets. The workflow uploads APKs and SHA-256 checksums as an artifact; artifact retention is configured in the workflow.

### Release-signing secrets

Use the secret names accepted by the workflow, such as `KEYSTORE`, `KEY_ALIAS`, `KEYSTORE_PASSWORD`, and optionally `KEY_PASSWORD` (or the documented `ANDROID_*` alternatives). Store values in GitHub Actions secrets, never in source files, commits, issues, or logs. Check the workflow before rotating or renaming secrets.

Optional integrations may use secrets such as `LASTFM_API_KEY` and `LASTFM_SECRET`. Builds should remain safe when optional integrations are not configured, where supported by the code.

## Before sharing an APK

- [ ] Confirm the workflow run completed successfully.
- [ ] Download the artifact from that exact run.
- [ ] Verify the expected APK exists and inspect the uploaded checksum file.
- [ ] Install on a test device and check launch, sign-in/configuration as applicable, playback, queue, navigation, background playback, and downloads.
- [ ] For releases, confirm the signing identity is the expected one and preserve the keystore and passwords securely.
- [ ] Do not distribute debug APKs as production releases.

## Troubleshooting

1. Open the failed Actions run and inspect the first meaningful error, not only the final Gradle failure.
2. Confirm JDK and Android SDK requirements match the current Gradle configuration.
3. Check dependency resolution and repository availability before changing dependency versions.
4. For signing failures, verify secret names, base64/file handling, alias, and passwords without printing secret values.
5. Re-run the relevant task locally or in a branch after fixing the cause.

**Verification note:** this document describes the configured workflow and suggested commands; it does not itself prove that a build has passed. Record actual run links and outcomes when verified.
