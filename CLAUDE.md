# Pracely: rules for Claude

Start with [`.claude/project-memory.md`](.claude/project-memory.md). It says which document covers what.

## Commits

- Never add a `Co-Authored-By` line to a commit message. `.claude/settings.json` turns it off for Claude Code; don't add one by hand either.
- Commit or push only when asked.

## Pull requests

- Every pull request targets `develop`, Dependabot's included. That isn't permission to merge it.

## Releases

- The next release is 2.0.0. Don't bump the version, tag or publish until the maintainer says it's time.

## Privacy

- Never log a tracking number, and never commit a real one.

## Before you call a change done

Run the full check:

```bash
./gradlew spotlessCheck test detekt :app:lintRelease --parallel --continue
```

[CONTRIBUTING.md](CONTRIBUTING.md) has the rest: release builds, device tests and the proxy.
