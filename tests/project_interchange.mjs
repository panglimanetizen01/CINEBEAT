import assert from "node:assert/strict";
import { mkdir, readFile, writeFile } from "node:fs/promises";
import { resolve } from "node:path";
import { fileURLToPath } from "node:url";
import { parseProjectV1, serializeProjectV1 } from "../desktop/src/project/project-format-v1.js";

const root = resolve(fileURLToPath(new URL("..", import.meta.url)));
const interchangeDir = resolve(root, "build/interchange");
const desktopFile = resolve(interchangeDir, "desktop-generated-v1.json");
const androidFile = resolve(root, "android/app/build/interchange/android-generated-v1.json");
const golden = JSON.parse(await readFile(resolve(root, "tests/fixtures/project-format-v1-golden.json"), "utf8"));
const expected = parseProjectV1(golden.valid.find((item) => item.id === "full-project").project);

async function prepare() {
  await mkdir(interchangeDir, { recursive: true });
  await writeFile(desktopFile, serializeProjectV1(expected) + "\n", "utf8");
  process.stdout.write(`Desktop serializer produced ${desktopFile}\n`);
}

async function verifyAndroid() {
  const androidJson = await readFile(androidFile, "utf8");
  const actual = parseProjectV1(androidJson);
  assert.deepEqual(actual, expected, "Android-generated project must round-trip through the Desktop v1 parser");
  process.stdout.write("PASS: Desktop parsed Android-generated Project Format v1 JSON with structural equality.\n");
}

const command = process.argv[2];
if (command === "prepare") await prepare();
else if (command === "verify-android") await verifyAndroid();
else {
  process.stderr.write("Usage: node tests/project_interchange.mjs <prepare|verify-android>\n");
  process.exitCode = 2;
}
