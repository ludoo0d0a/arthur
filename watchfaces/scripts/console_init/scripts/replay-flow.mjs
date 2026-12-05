#!/usr/bin/env node
/**
 * CLI: replay a single flow kind (default: create).
 * Full pipeline: scripts/replay-pipeline.mjs or ./replay.sh (default).
 */
import {
  requireSlug,
  parseArgs,
  ensureProfileDir,
} from "./lib.mjs";
import { runFlow } from "./run-flow.mjs";

const args = parseArgs(process.argv.slice(2));
const slug = requireSlug(args);
const flowKind =
  args.kind ||
  (args.declarations || args["replay-declarations"] ? "declarations" : null) ||
  (args["store-settings"] ? "store-settings" : null) ||
  (args["paid-app"] ? "paid-app" : null) ||
  "create";

async function main() {
  ensureProfileDir();
  await runFlow({
    slug,
    flowKind,
    flowPath: args.flow,
    keepOpen: false,
  });
  console.log("Done — Chrome left open.");
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
