import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import {
  evaluateDestinationPreflight,
} from "../desktop/src/publishing/preflight.js";

const registry = JSON.parse(readFileSync(
  new URL("../core/publishing-contract/v1/provider-capability-registry-v1.json", import.meta.url),
  "utf8",
));
const golden = JSON.parse(readFileSync(
  new URL("./fixtures/preflight-golden-v1.json", import.meta.url),
  "utf8",
));

function applyOverride(source, override) {
  if (!override) return source;
  const entries = source.entries.filter((entry) =>
    entry.platform !== override.platform || entry.deliveryType !== override.deliveryType
  );
  return { ...source, entries: [...entries, override] };
}

for (const scenario of golden.scenarios) {
  test(`golden preflight: ${scenario.id}`, () => {
    const report = evaluateDestinationPreflight({
      registry: applyOverride(registry, scenario.capabilityOverride),
      destination: scenario.destination,
      context: scenario.context,
      now: scenario.now,
    });
    const expected = scenario.expected;
    assert.equal(report.status, expected.status);
    assert.equal(report.decision, expected.decision);
    assert.deepEqual(report.reasons, expected.reasons);
    assert.deepEqual(report.capabilitySnapshot, expected.capabilitySnapshot);
    assert.equal(report.resolvedDeliveryMode ?? null, expected.resolvedDeliveryMode ?? null);
    assert.deepEqual(
      report.checks.map(({ checkId, status }) => ({ checkId, status })),
      expected.checks,
    );
  });
}
