#!/usr/bin/env node
import {
  loadConfig,
  parseArgs,
  listingManifestPath,
  DEVELOPER_ID,
} from "./lib.mjs";
import fs from "node:fs";

const args = parseArgs(process.argv.slice(2));
const slug = args.slug || args._[0] || "seasons";
const cfg = loadConfig(slug);

console.log(`## ${cfg.appName} (${cfg.package})`);
console.log(`slug: ${cfg.slug}`);
console.log(`paid: ${cfg.freeOrPaid} · lang: ${cfg.defaultLanguage} · category: ${cfg.category}`);
console.log(`privacy: ${cfg.contact.privacyPolicyUrl}`);
console.log(`developerId: ${cfg.developerId || DEVELOPER_ID}`);
console.log();

const d = cfg.declarations || {};
console.log("Declaration answers (use while recording):");
console.log(`  ads: ${d.containsAds}`);
console.log(`  advertisingId: ${d.advertisingId?.usesAdvertisingId}`);
console.log(`  dataSafety.collectsOrShares: ${d.dataSafety?.collectsOrShares}`);
console.log(`  health/gov/finance: ${d.healthApp}/${d.governmentApp}/${d.financialFeatures}`);
console.log(`  trader: ${d.traderStatus?.isTrader}`);
console.log(`  IARC: ${d.contentRating?.questionnaireCategory} — ${d.contentRating?.notes}`);
console.log();

for (const step of cfg.consoleSteps || []) {
  console.log(`### ${step.id}: ${step.title}`);
  for (const action of step.actions || []) {
    console.log(`  - ${action}`);
  }
  console.log();
}

const manifestPath = listingManifestPath(slug);
if (fs.existsSync(manifestPath)) {
  const m = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
  const pc = m.playConsole || {};
  console.log("Listing manifest playConsole:");
  console.log(`  path: ${manifestPath}`);
  console.log(`  appId: ${pc.appId || "(missing — run bootstrap after create)"}`);
  if (pc.dashboard) console.log(`  dashboard: ${pc.dashboard}`);
} else {
  console.log(`WARNING: listing manifest missing: ${manifestPath}`);
}
