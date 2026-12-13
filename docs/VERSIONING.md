# Versioning and releases

[Semantic Versioning](https://semver.org/). `version.properties` is the only source of truth;
`versionCode = MAJOR*10000 + MINOR*100 + PATCH` (so MINOR and PATCH stay below 100).

Before 1.0, a MINOR bump may contain breaking changes.

For Android builds, install Node.js/npm and run `cd editor-web && npm ci && npm test && npm run build`
before Gradle. CI runs these commands in both the build and release jobs. `package-lock.json` must be
generated and committed after changing `editor-web/package.json`.

## Release

1. Note changes under `[Unreleased]` in `CHANGELOG.md` as you work.
2. `scripts/bump-version.sh patch` (or `minor`, `major`).
3. Commit: `chore(release): vX.Y.Z`.
4. `git tag vX.Y.Z && git push origin main --tags`.

CI rejects a tag that does not match `version.properties` or a version missing from the changelog.

## Signing secrets (once)

```sh
keytool -genkeypair -keystore release.jks -alias lumen -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 release.jks
```

Add `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` under
*Settings → Secrets and variables → Actions*. Back up the keystore and never commit it: updates must be
signed with the same key.
