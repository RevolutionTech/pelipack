# Packing List

An offline Android app for writing packing lists and checking items off as you
pack. It has a Google Keep-style checklist and reusable templates you can
combine when starting a new list.

- Product spec: [docs/product-spec.md](docs/product-spec.md)
- Technical spec: [docs/technical-spec.md](docs/technical-spec.md)
- Contributor and agent guide: [AGENTS.md](AGENTS.md)

## Quick start

```
./gradlew assembleDebug                                       # build
./gradlew ktlintFormat detekt lint test verifyRoborazziDebug  # check before committing
```

Requires the latest stable Android Studio and JDK 21 (the app targets JVM 17).
