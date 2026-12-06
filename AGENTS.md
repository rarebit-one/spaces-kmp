# AGENTS.md — spaces-kmp

Guidance for coding agents working in **spaces-kmp**, the shared Kotlin Multiplatform library of
rarebit-one's first-party clients (heyarr-kmp and mnemosyne-kmp consume it). The org workspace's
rules (worktree-only, signed commits, issue hygiene) apply here.

**This repo is PUBLIC.** Never name a real machine, host, site, person or IP in code, docs,
commit messages or PR bodies.

## Modules and their boundaries

| Module | What belongs here |
|--------|-------------------|
| `:core` | The wire layer (package `one.rarebit.spaces.core`): `net/` (`HttpTransport`, `JsonScan`, `JsonWrite`, `JsonEscapes`, `JsonArrays`; `JdkHttpTransport` in `jvmMain`), `auth/Credential`, `crypto/Blake3`. |
| `:vault-client` | The trusted space plumbing (package `one.rarebit.spaces.vault`): `SpaceOpen`, `SpaceKeyring`, `SnapshotEnvelope`, `PersonalStateId`, `VaultSpaceClient`, `UploadConfirmations`, `StrictJson`. `api(:core)`. |
| `:catalog` | Publishes `gradle/libs.versions.toml` as `one.rarebit.spaces:catalog`. |
| `build-logic/` (included build) | The convention plugins `one.rarebit.spaces.{settings,lint,kmp-library}`, also published. |

Rules:

- **Only what more than one app shares lives here.** App-specific code (heyarr's media models,
  Mnemosyne's drive or albums) stays in its app's repo. This repo never depends on either app.
- **`commonMain` has no `java.*` / `android.*` / JVM-only APIs.** A platform need gets a seam with
  its actual in a platform source set (`JdkHttpTransport` is the `jvmMain` actual of `HttpTransport`).
- **Wire JSON is hand-read** (`JsonScan` in, `JsonWrite` out). No serialization library on the wire.
  `JsonScan` is a tolerant field scanner, so keep JSON test fixtures on one line.
- **Never change a wire label or a golden vector.** The vectors under `src/jvmTest/resources/vault/`
  are copies of heyarr-core's and void-which-binds-go's; re-copy them, never edit them. Labels that
  say "heyarr" are protocol constants: never rename them.
- **Wire parsers are held to heyarr-core's OpenAPI document.** `:core`'s `OpenApiContractTest` reads
  every module's sources as text and fails when a parser reads a key its endpoint does not declare in
  the vendored spec (`core/src/jvmTest/resources/openapi/`, refreshed by `scripts/refresh-openapi-spec.sh`;
  `openapi-contract.yml` checks heyarr-core main weekly). Map every new JSON reader there.
- **Never re-derive a Voidbind wire format.** Device credentials and the AEADs belong to
  `void-which-binds-client`.
- **The public API is a contract with other repos.** Bump `spaces` in `gradle/libs.versions.toml`
  on any API or wire change, and note why in the root `build.gradle.kts` version history.

## Build & test

JDK 21. Builds resolve the `void-which-binds-client` from GitHub Packages, so they need
`gpr.user`/`gpr.token` in `~/.gradle/gradle.properties` or `GITHUB_ACTOR`/`GITHUB_TOKEN`.

```sh
./gradlew build                                   # tests + ktlint + detekt, every module
./gradlew :core:jvmTest :vault-client:jvmTest     # fast JVM tests
./gradlew :vault-client:testAndroidHostTest       # the golden vectors on the android variant (SDK)
./gradlew -p build-logic test                     # the convention plugins
```

- The Android SDK is optional; the settings plugin detects it once (`hasAndroidSdk`).
- Lint findings that predate this repo are frozen in each module's `config/{ktlint,detekt}/baseline.xml`.
  Fix new findings instead of regenerating a baseline.

CI: `ci.yml` (build, tests and lint on every PR and on main; the `ci` job is the required check),
`pin-gate.yml` (the org's Actions pinning gate), `openapi-contract.yml` (weekly: the parsers against
heyarr-core main's spec), `publish.yml` (a `v*` tag publishes to GitHub Packages).

## Conventions

- **Commits / PRs:** Conventional Commits with a module scope: `feat(core): …`, `fix(vault): …`,
  `build(logic): …`, `ci: …`. PRs are squash-merged. The body explains the *why* and states what was
  verified locally versus left to CI.
- **Releases:** bump `spaces` in a PR, then tag `v<version>` on main once its CI is green.
- **Match the surrounding style.** Comments explain *why* (the constraint, the incident, the ADR).
