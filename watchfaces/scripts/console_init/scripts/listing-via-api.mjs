#!/usr/bin/env node
/**
 * After playConsole.appId exists, upload EN/FR listing via Play API.
 */
import fs from "node:fs";
import { spawnSync } from "node:child_process";
import {
  loadConfig,
  listingManifestPath,
  parseArgs,
  REPO_ROOT,
} from "./lib.mjs";

const args = parseArgs(process.argv.slice(2));
const slug = args.slug || args._[0] || "seasons";
const generate = args.generate !== false && args["no-generate"] !== true;
const dryRun = Boolean(args["dry-run"]);

const cfg = loadConfig(slug);
const manifestPath = listingManifestPath(slug);
if (!fs.existsSync(manifestPath)) {
  console.error(`Missing listing manifest: ${manifestPath}`);
  process.exit(1);
}
const manifest = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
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

if (generate) {
  run("python3", [
    "scripts/playstore/watchface_gen_listing_assets.py",
    "--slug",
    slug,
  ]);
}

const publishArgs = [
  "scripts/playstore/watchface_publish_listings.py",
  "--slug",
  slug,
  "--draft",
];
if (dryRun) publishArgs.push("--dry-run");
run("python3", publishArgs);

console.log("\n✓ listing step finished");
console.log(
  "Init remaining? python3 scripts/playstore/watchface_play_pipeline.py checklist --slug " +
    slug,
);
