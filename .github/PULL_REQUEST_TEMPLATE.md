## What changes for the user

<!-- One or two sentences. Link the issue if there is one. -->

## How it was tested

<!-- Tests added, plus the device or emulator and Android version you tried it on. -->

## Checklist

- [ ] Tests cover the change, and a bug fix has a test that fails without it
- [ ] `./gradlew spotlessCheck test detekt :app:lintRelease` passes
- [ ] No real tracking numbers, names, addresses or phone numbers in code, fixtures or screenshots
- [ ] No tracking numbers in logs, and no secrets in the app
- [ ] `PRIVACY.md` and the in-app privacy screens cover any new permission or data leaving the phone
- [ ] UI changes work with TalkBack, large text and dark mode
- [ ] `CHANGELOG.md` has a line under Unreleased, if users will notice the change
