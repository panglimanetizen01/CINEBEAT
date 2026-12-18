# Shared preflight golden fixtures

`preflight-golden-v1.json` is the cross-platform behavioral contract for the Desktop TypeScript and Android Kotlin preflight evaluators.

- Baseline capability data is loaded from `core/publishing-contract/v1/provider-capability-registry-v1.json`, never copied into this fixture.
- `capabilityOverride` objects are synthetic test-only capability entries used to exercise otherwise unreachable result branches.
- The synthetic `developers.example.test` URL is reserved test data and is not evidence of an actual provider integration.
- Expected values intentionally compare stable report fields and ordered check identifiers/statuses, not localized prose messages.
- Add a vector whenever a behavior change is made; both CI platforms must run it before merging.

Run:
- `cd desktop && npm test`
- `gradle -p android :app:testDebugUnitTest`
