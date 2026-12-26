# Release signing & AAB

Produce a signed Android App Bundle for Play Console upload.

## 1. Create an upload keystore (once)

```bash
keytool -genkey -v \
  -keystore pracely-upload.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias pracely
```

Store `pracely-upload.jks` **outside** git (Desktop/password manager vault is fine). Never commit it.

Enroll the app in **Play App Signing** when creating the Play app; upload this keystore as the *upload key*.

## 2. Local `keystore.properties`

```bash
cp keystore.properties.example keystore.properties
```

Edit paths and passwords (file is gitignored):

```properties
storeFile=/absolute/path/to/pracely-upload.jks
storePassword=••••
keyAlias=pracely
keyPassword=••••
```

## 3. Build the release AAB

```bash
./gradlew :app:bundleRelease
```

Output:

```text
app/build/outputs/bundle/release/app-release.aab
```

If `keystore.properties` is missing, Gradle still builds an **unsigned** release bundle (useful for CI smoke). Play upload requires the signed AAB.

## 4. Signed GitHub releases

Pushing a version tag runs the [release workflow](../../.github/workflows/release.yml). It runs the unit tests, builds a signed APK and AAB, adds SHA-256 checksums, and drafts a GitHub release from the changelog. Nothing is public until you publish the draft, and nothing is uploaded to Play.

### Add the signing secrets (once)

In the repository's **Settings → Secrets and variables → Actions**, add:

| Secret | Value |
|--------|-------|
| `PRACELY_KEYSTORE_BASE64` | the `.jks` file, base64-encoded |
| `PRACELY_STORE_PASSWORD` | store password |
| `PRACELY_KEY_ALIAS` | key alias |
| `PRACELY_KEY_PASSWORD` | key password |

On a Mac, this copies the encoded keystore to the clipboard:

```bash
base64 -i /absolute/path/to/pracely-upload.jks | pbcopy
```

The workflow stops with an error if any of them is missing.

### Make a release

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
2. In `CHANGELOG.md`, rename **Unreleased** to `[2.0.0] - YYYY-MM-DD` and start a new, empty Unreleased section.
3. Merge to `main`, then tag that commit. The tag must be `v` plus the `versionName`:

```bash
git tag -a v2.0.0 -m "Pracely 2.0.0" && git push origin v2.0.0
```

4. Check the draft on the Releases page and publish it.

Play signs its own copies with a different key. Someone who installed Pracely from Google Play can't update it with the GitHub APK, or the other way round, without uninstalling first. **Uninstalling deletes their deliveries unless they export a backup.**

To build signed locally without `keystore.properties`, set `PRACELY_STORE_FILE` to the keystore path, plus the three password and alias variables above.

## 5. Upload

1. Play Console → Production (or Internal testing) → Create release  
2. Upload `app-release.aab`  
3. Complete Data Safety + privacy policy URL first (see [`DATA_SAFETY.md`](./DATA_SAFETY.md) and [`../legal/DEPLOY.md`](../legal/DEPLOY.md))
