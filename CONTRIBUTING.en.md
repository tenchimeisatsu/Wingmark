# Contributing to Wingmark

Thank you for helping. This page explains how to build the project, propose a change, and report a bug.

Russian version: [CONTRIBUTING.md](./CONTRIBUTING.md)

By taking part, you agree to the [Code of Conduct](./CODE_OF_CONDUCT.md). Report security issues as described in [SECURITY.md](./SECURITY.md), not in a public issue.

## About the project

Wingmark is a free Android app for birdwatching in Russia. The journal stays on the phone. There are no ads, subscriptions, or accounts.

Source code is licensed under GNU GPL v3. Third-party libraries and data are listed in [NOTICE](./NOTICE). By sending a change, you agree that it will be included under the same license.

## How to build

You need JDK 17+, Android SDK with API 35, and Git.

```bash
git clone https://github.com/tenchimeisatsu/Wingmark.git
cd Wingmark
cp local.properties.template local.properties
```

Set the SDK path in `local.properties`, for example:

```properties
sdk.dir=/path/to/Android/sdk
```

Then:

```bash
./gradlew :app:assembleDebug
./gradlew test
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The OpenStreetMap map does not need an API key. If `wingmark.soundIdApiBaseUrl` is unset, song identification uses the public WildEcho service. Optional catalog and identification URLs can be set in `gradle.properties`.

Do not add `local.properties`, a keystore, or passwords to git.

## How to propose a change

1. If the change is large or alters app behaviour, open an issue first and describe the idea briefly.
2. Create a branch from current `main`.
3. Change only what the task needs. Do not rewrite neighbouring code without a reason.
4. Follow nearby files: Kotlin, Jetpack Compose, Hilt, screen state in `*UiState`.
5. Run `./gradlew test`. If the change affects the app build, also run `:app:assembleDebug`.
6. Open a pull request. Describe what changed and how to check it.

A change is not ready until the build and `./gradlew test` pass.

Keep commit messages short and specific, in Russian or English.

## Where to report a bug

Ordinary bugs and suggestions belong in [Issues](https://github.com/tenchimeisatsu/Wingmark/issues).

Please include:

- app version or commit;
- phone model and Android version;
- what you did, what you expected, and what happened;
- steps to reproduce the problem.

Do not attach other people’s personal data, keys, passwords, or a full sighting journal unless that is truly needed.

## Release signing

The release key is stored outside the repository. It is not generated in the project tree and is not committed.

For a local release build, set properties in `local.properties`, as Gradle `-P` properties, **or** as environment variables:

| `local.properties` / `-P` | Environment variable | Meaning |
|---------------------------|----------------------|---------|
| `wingmark.releaseStoreFile` | `WINGMARK_RELEASE_STORE_FILE` | path to a keystore outside the repository |
| `wingmark.releaseStorePassword` | `WINGMARK_RELEASE_STORE_PASSWORD` | store password |
| `wingmark.releaseKeyAlias` | `WINGMARK_RELEASE_KEY_ALIAS` | key alias |
| `wingmark.releaseKeyPassword` | `WINGMARK_RELEASE_KEY_PASSWORD` | key password |

If all four values are set and the keystore file exists, `./gradlew :app:assembleRelease` signs the APK with that key. If they are missing, the release build stays unsigned.

For GitHub Actions, the key and passwords belong only in repository secrets:

| Secret | Meaning |
|--------|---------|
| `WINGMARK_RELEASE_STORE_BASE64` | keystore in Base64 |
| `WINGMARK_RELEASE_STORE_PASSWORD` | store password |
| `WINGMARK_RELEASE_KEY_ALIAS` | key alias |
| `WINGMARK_RELEASE_KEY_PASSWORD` | key password |

The workflow `.github/workflows/release.yml` reads those secrets and does not store the key in the repository.

Optional for a normal debug build:

| `local.properties` | Environment variable |
|--------------------|----------------------|
| `wingmark.debugStoreFile` | `WINGMARK_DEBUG_STORE` |

If no debug keystore is set, the standard Android SDK debug key is used.

GitHub Actions secrets belong only in repository settings, not in project files.

## Documentation

Product and technical notes live in [`docs/`](./docs/README.md). Some internal documents still describe an earlier map implementation. For building and maps, follow this file and the root README: the app currently uses OpenStreetMap with no API key.
