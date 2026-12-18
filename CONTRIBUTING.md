# Contributing to Masjid Mode

Thank you for considering a contribution.

## Before you start

- Read the [README](README.md), [SRS](docs/SRS.md), and [Technical Specification](docs/TECHNICAL_SPECIFICATION.md).
- Check existing Issues before starting substantial work.
- For a large change, open an Issue first to discuss scope and design.

## Development principles

- Kotlin-first, readable, maintainable code.
- Keep UI, domain logic, and data access separated.
- Prefer offline-first behavior and data minimization.
- Explain permissions in context and request them only when needed.
- Never silently overwrite a user's manual sound-state change.
- Do not claim exact-time reliability where Android or device policy cannot guarantee it.
- Add tests for session overlap, restore behavior, schedule calculations, and permission-dependent paths.

## Pull requests

1. Use a focused branch and a clear commit message.
2. Explain the problem and proposed solution.
3. Include screenshots for visual changes.
4. Include tests or explain why tests are not applicable.
5. Update documentation when behavior or permissions change.

## Code style

Follow Kotlin and Android Studio formatting conventions. Avoid introducing dependencies without explaining their purpose and maintenance impact.

## Security and privacy

Do not commit API keys, signing keys, passwords, personal location data, device identifiers, or private user data. Report security issues privately to the repository owner rather than opening a public issue containing exploit details.
