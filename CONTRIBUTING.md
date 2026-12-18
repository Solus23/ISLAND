# Contributing to Dynamic Island Android

Thank you for contributing! Please follow the project branch and quality workflow:

## Branching Workflow

- `main`: Production-ready releases.
- `develop`: Active integration branch.
- `feature/<short-name>`: Feature and bugfix branches branched from `develop` and merged via Pull Request.

## Before Opening a Pull Request

1. Ensure Kotlin code follows MVVM separation and Material 3 design tokens.
2. Add or update unit/Robolectric tests in `app/src/test/`.
3. Verify compilation, tests, and lint locally:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
   ```
4. Never commit API keys, keystores, `local.properties`, or `build/` artifacts.
