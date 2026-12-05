#!/usr/bin/env node
/**
 * Create configs/<slug>.json from configs/_template.json.
 *
 * Fills REPLACE_SLUG / REPLACE_NAME and overlays package / appName / playConsole /
 * listingsDir from the watchface listing manifest (+ title.txt / strings.xml).
 *
 *   npm run init-config -- --slug aurora
 *   npm run init-config -- --slug futurist --force
 */
import fs from "node:fs";
import path from "node:path";
import {
  CONFIGS_DIR,
  REPO_ROOT,
  ensureListingManifest,
  listingManifestPath,
  parseArgs,
  requireSlug,
  saveConfig,
} from "./lib.mjs";

const TEMPLATE_PATH = path.join(CONFIGS_DIR, "_template.json");

const args = parseArgs(process.argv.slice(2));
const slug = requireSlug(args);
const force = Boolean(args.force);

const outPath = path.join(CONFIGS_DIR, `${slug}.json`);
if (fs.existsSync(outPath) && !force) {
  console.error(`Config already exists: ${outPath}`);
  console.error("Pass --force to overwrite.");
  process.exit(1);
}

if (!fs.existsSync(TEMPLATE_PATH)) {
  console.error(`Missing template: ${TEMPLATE_PATH}`);
  process.exit(1);
}

function titleCaseSlug(s) {
  return String(s)
    .split(/[-_]+/)
    .filter(Boolean)
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase())
    .join(" ");
}

function readTitleTxt(slugName) {
  const candidates = [
    path.join(
      REPO_ROOT,
      "doc/playstore/watchfaces",
      slugName,
      "listings/1.0.0/en-US/title.txt",
    ),
    path.join(
      REPO_ROOT,
      "doc/playstore/watchfaces",
      slugName,
      "listings/1.0.0/en/title.txt",
    ),
  ];
  for (const p of candidates) {
    if (fs.existsSync(p)) {
      const t = fs.readFileSync(p, "utf8").trim();
      if (t) return t;
    }
  }
  return null;
}

function readAppNameFromStrings(slugName) {
  const stringsPath = path.join(
    REPO_ROOT,
    "watchfaces",
    `face-${slugName}`,
    "src/main/res/values/strings.xml",
  );
  if (!fs.existsSync(stringsPath)) return null;
  const xml = fs.readFileSync(stringsPath, "utf8");
  const m = xml.match(/<string\s+name="app_name">([^<]+)<\/string>/);
  return m ? m[1].trim() : null;
}

function loadListingManifest(slugName) {
  const p = listingManifestPath(slugName);
  if (!fs.existsSync(p)) return { path: p, data: null };
  return { path: p, data: JSON.parse(fs.readFileSync(p, "utf8")) };
}

const displayName = titleCaseSlug(slug);
const appName =
  readTitleTxt(slug) ||
  readAppNameFromStrings(slug) ||
  `Genart ${displayName}`;
const nameOnly = appName.replace(/^Genart\s+/i, "").trim() || displayName;

const { path: manifestPath, data: manifest } = loadListingManifest(slug);
const packageName =
  (manifest && manifest.package) || `fr.geoking.face.${slug}`;
const version =
  (manifest && manifest.version) || "1.0.0";
const locales =
  Array.isArray(manifest?.locales) && manifest.locales.length
    ? manifest.locales.map((l) => l.playLocale || l.lang).filter(Boolean)
    : ["en-US", "fr-FR"];
const listingsDir = `doc/playstore/watchfaces/${slug}/listings/${version}`;
const appId = manifest?.playConsole?.appId || "";
const optInUrl = manifest?.playConsole?.optInUrl || "";
const developerId =
  manifest?.playConsole?.developerId || "8648842673731499425";

let text = fs.readFileSync(TEMPLATE_PATH, "utf8");
text = text
  .replaceAll("REPLACE_SLUG", slug)
  .replaceAll("REPLACE_NAME", nameOnly);

const cfg = JSON.parse(text);
cfg.slug = slug;
cfg.package = packageName;
cfg.appName = appName;
cfg.developerId = developerId;
cfg.storeListing = {
  ...(cfg.storeListing || {}),
  locales,
  listingsDir,
};
cfg.playConsole = {
  ...(cfg.playConsole || {}),
  appId: appId || cfg.playConsole?.appId || "XXXX",
  optInUrl: optInUrl || cfg.playConsole?.optInUrl || "",
};

// Refresh consoleSteps that mention appName / slug (template already substituted).
if (Array.isArray(cfg.consoleSteps)) {
  for (const step of cfg.consoleSteps) {
    if (!Array.isArray(step.actions)) continue;
    step.actions = step.actions.map((a) =>
      String(a)
        .replace(/App name: \(see appName\)/, `App name: ${appName}`)
        .replaceAll("REPLACE_SLUG", slug)
        .replaceAll("REPLACE_NAME", nameOnly),
    );
  }
}

const written = saveConfig(slug, cfg);
const ensured = ensureListingManifest(slug, cfg);

console.log(`✓ wrote ${path.relative(REPO_ROOT, written)}`);
console.log(`  slug:      ${cfg.slug}`);
console.log(`  package:   ${cfg.package}`);
console.log(`  appName:   ${cfg.appName}`);
console.log(`  listings:  ${cfg.storeListing.listingsDir}`);
console.log(`  appId:     ${cfg.playConsole.appId}`);
if (ensured.created) {
  console.log(`✓ wrote ${path.relative(REPO_ROOT, ensured.manifestPath)}`);
} else if (!manifest) {
  console.log(`  note: package/appName derived from slug / face strings.`);
}
console.log("\nNext:");
console.log(`  npm run checklist -- --slug ${slug}`);
console.log(`  ./login.sh`);
console.log(`  ./record.sh --slug ${slug} --drive`);
console.log(`  # or replay stable create flow:`);
console.log(`  ./replay.sh --slug ${slug}`);