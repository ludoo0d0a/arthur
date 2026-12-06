#!/usr/bin/env node
/**
 * After playConsole.appId exists, upload EN/FR listing via Play API.
 */
import { spawnSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";
import {
  loadConfig,
  requireSlug,
  ensureListingManifest,
  parseArgs,
  REPO_ROOT,
} from "./lib.mjs";

const args = parseArgs(process.argv.slice(2));
const slug = requireSlug(args);
const generate = args.generate !== false && args["no-generate"] !== true;
const dryRun = Boolean(args["dry-run"]);

const cfg = loadConfig(slug);
const { manifestPath, data: manifest, created } = ensureListingManifest(slug, cfg);
if (created) {
  console.log(`Created listing manifest: ${manifestPath}`);
}
const appId = manifest.playConsole?.appId || cfg.playConsole?.appId;
if (!appId) {
  console.error(
    `No playConsole.appId for ${slug}. Create the app, then:\n` +
      `  npm run bootstrap -- --slug ${slug} --app-id <APP_ID>`,
  );
  process.exit(1);
}

console.log(`Listing via API — slug=${slug} appId=${appId}`);

function run(cmd, cmdArgs) {
  console.log(`\n$ ${cmd} ${cmdArgs.join(" ")}`);
  const r = spawnSync(cmd, cmdArgs, {
    cwd: REPO_ROOT,
    encoding: "utf8",
    stdio: "inherit",
  });
  if (r.status !== 0) {
    process.exit(r.status || 1);
  }
}

const shotsDir = path.join(REPO_ROOT, "screenshots", "watchfaces", slug);
const hasInteractive = fs.existsSync(path.join(shotsDir, "interactive.png"));
if (!hasInteractive) {
  console.warn(
    `⊘ listing skipped — missing screenshots/watchfaces/${slug}/interactive.png\n` +
      `  Generate first: watchfaces/scripts/regen_assets.sh --face ${slug} --listings`,
  );
  // Exit 10 = soft skip (pipeline must not mark listing done)
  process.exit(10);
}

if (generate) {
  run("python3", [
    "watchfaces/scripts/gen_listing_assets.py",
    "--slug",
    slug,
  ]);
}

const publishArgs = [
  "watchfaces/scripts/publish_listings.py",
  "--slug",
  slug,
  "--draft",
];
if (dryRun) publishArgs.push("--dry-run");
run("python3", publishArgs);

console.log("\n✓ listing step finished");
console.log(
  "Init remaining? python3 watchfaces/scripts/play_pipeline.py checklist --slug " +
    slug,
);
