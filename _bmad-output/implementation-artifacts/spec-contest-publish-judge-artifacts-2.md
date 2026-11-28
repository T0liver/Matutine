---
title: 'Publish a 0.1.0 GitHub Release the judge can download'
type: 'feature'
created: '2026-11-28'
status: 'done'
route: 'dispatch'
review_loop_iteration: 0
baseline_commit: 'cf8747edef476d349b8927f4feeacb45575e8b7a'
context: []
---

<frozen-after-approval reason="human-owned intent — do not modify unless human renegotiates">

## Intent

**Problem:** `.github/workflows/release.yml` builds an APK, an AAB, a Linux deb, a Windows msi, an unsigned macOS dmg, and a Docker image tarball, then stops at Actions artifact uploads. This clone has only `main`, `gh release list` is empty, and the README judge path is a local Gradle or Docker build. A judge cannot download installable files.

**Approach:** Finish that workflow so one run publishes GitHub Release `v0.1.0` with the six versioned files below. Keep each desktop installer on its matching runner and the macOS build unsigned. Keep the token and the Gemini key out of the image. Point the README judge path at those downloads and keep the local debug steps. Push `main`, then push branch `release` at the same commit so the new workflow runs. Link that run from the ticket notes.

## Boundaries & Constraints

**Always:**
- Published names, exactly: `matutine-android-v0.1.0.apk`, `matutine-android-bundle-v0.1.0.aab`, `matutine-linux-v0.1.0.deb`, `matutine-windows-v0.1.0.msi`, `matutine-macos-v0.1.0.dmg`, `matutine-server-v0.1.0.tar.gz`. Release tag `v0.1.0`. No git tag or GitHub release exists yet; Gradle `versionName` `1.0` and `packageVersion` `1.0.0` stay as installer metadata.
- Linux deb on `ubuntu-latest`, Windows msi on `windows-latest`, macOS dmg on `macos-latest`, unsigned and not notarized. Android and the image build stay on Ubuntu. A later job only collects and publishes; it does not rebuild desktop installers.
- Docker build passes no token and no Gemini key. `server/Dockerfile` keeps secrets as runtime env (`MATUTINE_TOKEN`, `MATUTINE_GEMINI_KEY`), not image build args.
- The same commit is on `main` and `release`. Push `main` first, then `release`, with no force-push. `contents: write` so the workflow can create the release.
- README keeps local `./gradlew :app:desktopApp:run`, `./gradlew :app:androidApp:installDebug`, and `docker build` / `docker run`. It also links the six release assets. Server download is `docker load` of the tarball, not a registry pull, and stays LAN-only.

**Never:**
- Do not edit `sprint-status.yaml`. Do not change story 1.11 or 3.8 status.
- Do not add iOS, signing, notarization, or a `java -jar` artifact.
- Do not bake `MATUTINE_TOKEN` or `MATUTINE_GEMINI_KEY` into the image or the workflow build.
- Do not force-push. Do not publish a draft release.

## I/O & Edge-Case Matrix

| Scenario | Input / State | Expected Output / Behavior | Error Handling |
|----------|--------------|---------------------------|----------------|
| Push `release` | Branch `release` at the publishing commit, version 0.1.0 | Release `v0.1.0` with the six names attached | Publish fails if any of the six files is missing |
| Merged `version` PR | PR merged to `main` with label `version` | Same six assets on `v0.1.0` | Same missing-file failure |
| Docker image | `docker build -f server/Dockerfile` with no secret build-args | Image runs; token and Gemini key come from process env | Do not add secret `ARG`/`ENV` |
| macOS | `macos-latest`, `packageReleaseDmg` only | `matutine-macos-v0.1.0.dmg` | Do not sign or notarize |

</frozen-after-approval>

## Code Map

- `.github/workflows/release.yml` — five parallel jobs, upload names `matutine-android-apk`, `matutine-android-aab`, `matutine-desktop-linux-deb`, `matutine-desktop-windows-msi`, `matutine-desktop-macos-dmg`, `matutine-server-docker-image`. Triggers: push to `release`, or a closed PR to `main` that merged with label `version`. No release job and no secrets. Reuse the jobs, runners, Gradle tasks, and `docker save | gzip`. Add one publish job with `needs` on all five.
- `server/Dockerfile` — build stage `./gradlew :server:buildFatJar`; runtime comment lines 12–14; only baked env is `MATUTINE_DATA=/data` (line 15). Do not change.
- `server/src/main/kotlin/hu/toliver/matutine/Application.kt` — `getenv` for `MATUTINE_TOKEN` (~57), `MATUTINE_TIMEZONE` (~66), `MATUTINE_GENERATION_TIME` (~71), `MATUTINE_GEMINI_KEY` (~73). Do not change.
- `app/androidApp/build.gradle.kts` — `versionName = "1.0"` (line 36), no `signingConfig`. Tasks `:app:androidApp:assembleRelease` and `:app:androidApp:bundleRelease`. Do not change.
- `app/desktopApp/build.gradle.kts` — `packageVersion = "1.0.0"` (line 25), formats Dmg, Msi, Deb. Tasks `packageReleaseDeb`, `packageReleaseMsi`, `packageReleaseDmg`. Do not change.
- `README.md` — judge sections at lines 19, 33, and 58; line 5 still says Actions is Story 1.11 and the steps are local debug; line 91 says a registry pull is out of scope. Remote `https://github.com/T0liver/Matutine.git`. Asset URL shape: `https://github.com/T0liver/Matutine/releases/download/v0.1.0/<filename>`.
- `_bmad-output/implementation-artifacts/spec-contest-publish-judge-artifacts.md` — source ticket. Append the workflow run URL under notes after the run. Do not rewrite its problem statement.
- `_bmad-output/implementation-artifacts/sprint-status.yaml` — `1-11-...` and `3-8-...` are already `done`. Do not touch.

## Tasks & Acceptance

**Execution:**
- [x] `.github/workflows/release.yml` — add a publish job that downloads the five build artifacts, renames the single file in each to the six required names, and publishes GitHub Release `v0.1.0` — judges download one release, not Actions artifacts.
- [x] `README.md` — add the `v0.1.0` download links beside the existing local Desktop, Android, and server steps, including `docker load` for `matutine-server-v0.1.0.tar.gz` — the judge path offers the release and the local build.
- [x] Push `main`, then create and push `release` at that commit (no force) — the push is what runs the finished workflow.
- [x] `_bmad-output/implementation-artifacts/spec-contest-publish-judge-artifacts.md` — after the run succeeds, append the workflow run URL — the ticket asks for that link.
- [x] Confirm the six release assets and that the image build has no secret build-args — this is the check for the matrix; there is no local unit test for Actions.

**Acceptance Criteria:**
- Given the workflow run on `release` succeeds, when a judge opens Release `v0.1.0`, then all six files are attached under the required names and can be downloaded without building.
- Given a fresh clone of `main`, when a judge reads the README, then each client and the server can be downloaded from that release or built with the existing local steps.
- Given the Docker build in the workflow, when the image is inspected, then `MATUTINE_TOKEN` and `MATUTINE_GEMINI_KEY` are not build args or baked env.

## Implementation Notes

- Publish job downloads the six build artifacts, renames each single file, and creates GitHub Release `v0.1.0` (not a draft).
- The Android job passes `packages: platform-tools` because `android-actions/setup-android@v3` still tries to install the removed SDK `tools` package.
- The publish job checks out the repo and passes `--repo` so `gh release create` can tag `v0.1.0` without discovering the repository from an empty workspace.
- Publishing run: https://github.com/T0liver/Matutine/actions/runs/46149915755
- Review patch: label checks use exact membership, and the README says `docker load -i` takes the path to the downloaded tarball.

## Spec Change Log

## Review Triage Log

- `false` — Publish `if` drops `success()` and still runs after a failed build. Run 46147453723 failed Android and skipped Publish GitHub Release.
- `low` — `contains(join(labels, ','), 'version')` matches a label that merely contains that substring, then `--clobber`s `v0.1.0`. The expression is real at `release.yml` lines 186–189 and on the five build jobs. Route: patch, exact label membership.
- `low` — A later push uploads assets and leaves tag `v0.1.0` on `15bdced`. Rejected: that commit created the release, the later commit only added the ticket note, and the spec does not require moving the tag.
- `false` — Draft check runs after upload so a draft stays a draft. Create does not pass `--draft`; the live release has `isDraft` false, and a draft fails the job.
- `low` — A failed name check leaves leftover assets. Rejected: upload sends exactly the six names, and the live release is exactly those six.
- `maybe-false` — `cancel-in-progress` can cut `--clobber` off halfway. Not observed; both publish jobs finished. If true, a judge could see a partial asset list. Deferred.
- `maybe-false` — Closed `version` PR checkout uses a merge ref GitHub deletes, and `merge_commit_sha` can be null or a squash commit. The push path is what published `v0.1.0`. An empty SHA exits 1. Deferred as a pre-existing closed-PR trigger.
- `high` — `matutine-android-v0.1.0.apk` has no `META-INF/MANIFEST.MF`; `apksigner` reports `DOES NOT VERIFY`. Rejected for this story: `assembleRelease` had no `signingConfig` before this change, and the frozen spec forbids adding signing.
- `false` — Desktop downloads omit install and Gatekeeper steps. The README labels the dmg unsigned and not notarized and keeps the local steps the spec required.
- `low` — `docker load -i matutine-server-v0.1.0.tar.gz` does not say the argument is a path to the downloaded file. Route: patch, one sentence in the server judge path.
- `low` — No note that the deb and image are linux/amd64 and the dmg is the `macos-latest` architecture. Rejected: the spec requires matching runners, and a new architecture essay is more than a direct correction for everyday contest use.
- `false` — Public names say `v0.1.0` while `versionName` stays `1.0` and `packageVersion` stays `1.0.0`. The spec requires those Gradle versions to stay.
- `false` — No checksum assets and no CI scan for secrets in the image. The spec requires exactly six names. Image inspect showed app env `MATUTINE_DATA` only.
- `low` — Existing release is not retargeted when assets are re-uploaded. Same evidence as the tag row above. Rejected.
- `maybe-false` — `gh release create --target` is ignored when tag `v0.1.0` already exists and the release does not. The live path is `gh release upload` because the release exists. Deferred.
- `maybe-false` — `gh release upload --clobber` can delete assets before a failed upload, and the name check then does not run. The second publish run succeeded and the six names are still attached. Deferred.
- `false` — Two publish jobs can `--clobber` at once. Concurrency is `release-${{ github.event_name }}-${{ github.ref }}` with `cancel-in-progress`; the second push started after the first run completed.

## Verification

**Commands:**
- `gh release view v0.1.0 --json tagName,isDraft,url,assets` — expected: tag `v0.1.0`, `isDraft` false, exactly the six asset names.
- `gh run list --branch release --workflow release.yml --limit 1` — expected: the publishing run completed success, and its URL is in the ticket notes.
- `git status --short && git rev-parse main release` — expected: clean tree; `main` and `release` are the same commit; the push was not a force-push.
- `rg -n "MATUTINE_TOKEN|MATUTINE_GEMINI_KEY|build-arg" .github/workflows/release.yml server/Dockerfile` — expected: Dockerfile runtime comment only; workflow has no secret build-arg.
