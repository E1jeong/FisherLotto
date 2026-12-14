# data Module Guide

## Scope

Repository and use-case implementations (`usecase/`), Retrofit services and DTOs (`model/`), Room, DataStore, Billing, and DTO/entity-to-domain mappers.

## Orient First

- `data/src/main/java/com/queentech/data/usecase/`
- `data/src/main/java/com/queentech/data/database/`
- `data/src/main/java/com/queentech/data/di/`

## Boundary & Architecture Constraints

Depends on `domain` only. Keep DTOs, Room entities, and provider responses inside `data`; map them to domain models at the boundary.

## Change Gates

- Any persisted Room schema change requires bumping `AppDatabase.version` and registering a `Migration` in `di/DatabaseModule.kt`; the build exports the schema to `data/schemas/`, so commit the new version's JSON with the change.
- Wrap `Result`-returning repository and use-case calls in `util/ResultOf.kt` `resultOf {}`, not `runCatching` or `catch (e: Exception)`; it rethrows `CancellationException` so a cancelled caller never runs its failure branch.
- Billing entitlement and token handling must remain idempotent and provider-verified.
- Release builds run R8. Gson maps JSON by field name, so `consumer-rules.pro` keeps `com.queentech.data.model.**` and the cached `NewsArticle`; any other class serialized with Gson needs its own keep rule.

## Verify

```powershell
.\gradlew.bat :data:test
```

Use `./gradlew :data:test` outside Windows.
