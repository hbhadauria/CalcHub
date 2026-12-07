# CalcHub CI/CD Workflows

This directory automates pull request validation, security analysis, Google Play Store releases, and GitHub Releases.

## Workflow Naming Convention

| Prefix | Meaning | How it runs |
| --- | --- | --- |
| `CI:` | Continuous Integration & security checks | Automatic on pull requests, pushes to `main`, or weekly schedule |
| `Release 1:` / `Release 2:` / `Release 3:` | Maintainer release sequence (run in order) | Manual `workflow_dispatch` on `main` |
| `Reusable:` | Shared pipeline building blocks | Called via `workflow_call` (plus optional standalone dispatch) |

## Automatic Checks (Every PR & `main` Push)

1. **`CI: PR & Main Checks (Tests, Coverage & Lint)`** ([unit-test.yml](unit-test.yml))
   - Validates the Gradle wrapper, sets up Temurin JDK 25, runs unit + Robolectric UI tests, generates JaCoCo coverage, runs `lintDebug`, compiles `debug` & `androidTest`, and verifies the merged debug `AndroidManifest.xml` contains zero network permissions (`INTERNET`, `ACCESS_NETWORK_STATE`).
2. **`CI: Security (CodeQL & Dependency Review)`** ([codeql.yml](codeql.yml))
   - Runs CodeQL `security-extended` static analysis (`java-kotlin` + `actions`) on `main`, PRs, and weekly schedules, plus GitHub Dependency Review (`high`+ severity fail threshold) on pull requests.

## Release Sequence (1 -> 2 -> 3)

```text
  [1. Release 1: Prepare Release PR]   (sets VERSION_NAME, optional VERSION_CODE +1, promotes CHANGELOG)
                 |
                 v  (review & merge PR into main)
  [2. Release 2: Play Store Pipeline]  (bump-version.yml -> checks -> build-bundle.yml -> deploy-playstore.yml)
                 |
                 v  (Play Store track deployed & updated build number committed on main)
  [3. Release 3: Publish GitHub Release] (tests & lint -> tag vX.Y.Z at exact Play Store build -> GitHub Release)
```

### Build Number Rule (`VERSION_CODE`)
Google Play rejects any new App Bundle whose `VERSION_CODE` (`versionCode`) is not strictly greater than all previously uploaded builds. Because of this:
- [`bump-version.yml`](bump-version.yml) (`Reusable: Bump Version`) defaults **`bump_version_code` to `'yes'`** (`+1`) for every release prep and Play Store run.
- Both `prepare-release.yml` and `release.yml` keep **`bump_version_code: 'no'`** as an explicit manual option so you do not waste build numbers when **retrying after a Google Play Store API outage** (or when `Release 1` already incremented `VERSION_CODE` and you want `Release 2` to reuse that build number).
- Standalone Play Store deployment ([deploy-playstore.yml](deploy-playstore.yml)) only accepts `workflow_call` from `release.yml`, so every upload still goes through version resolution, selected checks, and a freshly built & offline-verified signed AAB.

### Step-by-Step Guide

1. **For a full public release (`vX.Y.Z`)**:
   - **Step 1 — Run `Release 1: Prepare Release PR`** on `main` with the semantic version (for example `3.2.0`). It sets `VERSION_NAME`, updates `VERSION_CODE` (`+1` by default, or `'no'` to let Step 2 increment it), moves `## [Unreleased]` notes under `## [X.Y.Z]` (keeping an empty `## [Unreleased]` section), runs unit tests & lint, and opens a `release/vX.Y.Z` pull request. Review and merge the PR into `main`.
   - **Step 2 — Run `Release 2: Play Store Release Pipeline`** on `main` and choose the target track (`internal`, `alpha`, `beta`, or `production`). Leave `version_name` empty (already set in Step 1). Use `bump_version_code: 'yes'` for a new Play Store build (or `'no'` if Step 1 already incremented `VERSION_CODE` and hasn't been uploaded yet, or when retrying an outage). It runs `bump-version.yml`, enabled checks (`unit-test.yml`, optional `codeql.yml`, optional `instrumentation-test.yml`), `build-bundle.yml` (offline-verified signed AAB), and `deploy-playstore.yml` (`play-store-<track>` environment).
   - **Step 3 — Run `Release 3: Publish GitHub Release`** on `main`. It verifies unit tests & lint, combines `CHANGELOG.md` notes with GitHub's generated PR notes, creates annotated tag `vX.Y.Z` at that exact Play Store build number, and publishes the GitHub Release.

2. **For an internal / closed-testing Play Store build (before public release)**:
   - Run **`Release 2: Play Store Release Pipeline`** directly on `main` with `track: internal` (or `alpha`), `bump_version_code: 'yes'` (unless retrying after an API failure), and `version_name` blank. Run Steps 1 and 3 only when ready to publish a named release.

## Reusable Building Blocks
- [`bump-version.yml`](bump-version.yml) (`Reusable: Bump Version`) — updates `version.properties`, optionally promotes `CHANGELOG.md`, and pushes `[skip ci]` commit when changed (`workflow_call` + `workflow_dispatch`).
- [`instrumentation-test.yml`](instrumentation-test.yml) (`Reusable: Instrumentation Tests (Emulator)`) — runs `connectedDebugAndroidTest` on API 30 emulator.
- [`build-bundle.yml`](build-bundle.yml) (`Reusable: Build Signed AAB`) — signs `bundleRelease`, verifies zero network permissions in the merged release manifest, and uploads artifacts.
- [`deploy-playstore.yml`](deploy-playstore.yml) (`Reusable: Deploy AAB to Play Store`) — `workflow_call`-only upload to Google Play Console tracks.
