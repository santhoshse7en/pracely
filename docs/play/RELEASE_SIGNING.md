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

## 4. Optional CI secrets

For GitHub Actions signing later, map the same fields to secrets and write `keystore.properties` in the workflow, or pass:

| Env var | Maps to |
|---------|---------|
| `PRACELY_STORE_FILE` | path to `.jks` |
| `PRACELY_STORE_PASSWORD` | store password |
| `PRACELY_KEY_ALIAS` | key alias |
| `PRACELY_KEY_PASSWORD` | key password |

## 5. Upload

1. Play Console → Production (or Internal testing) → Create release  
2. Upload `app-release.aab`  
3. Complete Data Safety + privacy policy URL first (see [`DATA_SAFETY.md`](./DATA_SAFETY.md) and [`../legal/DEPLOY.md`](../legal/DEPLOY.md))
