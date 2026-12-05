#!/usr/bin/env node
/**
 * Persist Play Console appId into:
 *  - configs/<slug>.json → playConsole.appId
 *  - doc/playstore/watchfaces/<slug>/listings/1.0.0/manifest.json → playConsole
 * Also invokes Python pipeline bootstrap when available.
 */
import { spawnSync } from "node:child_process";
import {
  loadConfig,
  saveConfig,
  writeListingPlayConsole,
  parseArgs,
  REPO_ROOT,
  DEVELOPER_ID,
} from "./lib.mjs";

const args = parseArgs(process.argv.slice(2));
const slug = args.slug;
const appId = args["app-id"] || args.appId;
const optInUrl = args["opt-in-url"] || args.optInUrl || "";

if (!slug || !appId) {
  console.error(
    "Usage: npm run bootstrap -- --slug seasons --app-id <APP_ID> [--opt-in-url <URL>]",
  );
  process.exit(2);
}

const cfg = loadConfig(slug);
cfg.playConsole = {
  ...(cfg.playConsole || {}),
  appId: String(appId),
  ...(optInUrl ? { optInUrl } : {}),
};
const configPath = saveConfig(slug, cfg);
console.log(`✓ config updated: ${configPath}`);

const { manifestPath, playConsole } = writeListingPlayConsole(slug, {
  appId,
  optInUrl,
  developerId: cfg.developerId || DEVELOPER_ID,
});
console.log(`✓ listing manifest: ${manifestPath}`);
console.log(`  dashboard: ${playConsole.dashboard}`);

const py = spawnSync(
  "python3",
  [
    "scripts/playstore/watchface_play_pipeline.py",
    "bootstrap",
    "--slug",
    slug,
    "--app-id",
    String(appId),
    ...(optInUrl ? ["--opt-in-url", optInUrl] : []),
  ],
  { cwd: REPO_ROOT, encoding: "utf8" },
);
if (py.status !== 0) {
  // Node already wrote the manifest; Python bootstrap is best-effort dual path.
  console.warn("Python bootstrap note:");
  console.warn(py.stderr || py.stdout || `exit ${py.status}`);
} else {
  console.log(py.stdout.trim());
}

console.log("\nNext: npm run listing -- --slug " + slug);
