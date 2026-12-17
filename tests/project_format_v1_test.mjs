import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import {
  migrateProjectToV1,
  parseProjectV1,
  ProjectFormatError,
  serializeProjectV1,
  UnsupportedProjectVersionError,
} from "../desktop/src/project/project-format-v1.js";

const golden = JSON.parse(readFileSync(
  new URL("./fixtures/project-format-v1-golden.json", import.meta.url),
  "utf8",
));

test("golden fixture declares Project Format v1", () => {
  assert.equal(golden.version, 1);
  assert.ok(golden.valid.length >= 1);
  assert.ok(golden.invalid.length >= 1);
});

for (const vector of golden.valid) {
  test(`Project Format v1 accepts ${vector.id}`, () => {
    const parsed = parseProjectV1(JSON.stringify(vector.project));
    assert.deepEqual(parsed, vector.project);
    assert.deepEqual(parseProjectV1(parsed), parsed);
    assert.deepEqual(migrateProjectToV1(parsed), parsed);
    assert.deepEqual(JSON.parse(serializeProjectV1(parsed)), vector.project);
  });
}

for (const vector of golden.invalid) {
  test(`Project Format v1 rejects ${vector.id}`, () => {
    if (vector.id === "unsupported-version") {
      assert.throws(() => parseProjectV1(vector.project), UnsupportedProjectVersionError);
    } else {
      assert.throws(() => parseProjectV1(vector.project), ProjectFormatError);
    }
  });
}

test("malformed JSON is rejected with a typed error", () => {
  assert.throws(() => parseProjectV1("{"), ProjectFormatError);
});

test("unknown future schema versions fail closed", () => {
  assert.throws(() => migrateProjectToV1({ schemaVersion: 99 }), UnsupportedProjectVersionError);
});

test("serializer validates untrusted in-memory project objects", () => {
  const invalid = {
    ...golden.valid[0].project,
    analysis: { bpm: 0 },
  };
  assert.throws(() => serializeProjectV1(invalid), ProjectFormatError);
});
