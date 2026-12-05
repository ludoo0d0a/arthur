#!/usr/bin/env node
/**
 * CLI: load configs/<slug>.json + flows/*.flow.json, run engine.
 * Page control lives in scripts/engine/; flow data stays in JSON.
 */
import { chromium } from "playwright";
import fs from "node:fs";
import {
  loadConfig,
  requireSlug,
  resolveFlowPath,
  parseArgs,
  ensureProfileDir,
  writeListingPlayConsole,
  saveConfig,
  DEVELOPER_ID,
  CONSOLE_HOME,
  connectConsoleBrowser,
} from "./lib.mjs";
import { FlowRunner } from "./engine/index.mjs";

const args = parseArgs(process.argv.slice(2));
const slug = requireSlug(args);
const cfg = loadConfig(slug);

const flowPath = resolveFlowPath(slug, "create", { override: args.flow });
if (!flowPath) {
  console.error(`Missing flow for ${slug} (no slug-specific or flows/_create.flow.json)`);
  console.error(`Record with: ./record.sh --slug ${slug} --drive`);
  process.exit(1);
}

const flow = JSON.parse(fs.readFileSync(flowPath, "utf8"));

function resolveAppId() {
  const fromCfg = cfg.playConsole?.appId;
  if (fromCfg && /^\d+$/.test(String(fromCfg))) return String(fromCfg);
  return "";
}

function subst(s) {
  if (s == null) return s;
  return String(s)
    .replaceAll("{{appName}}", cfg.appName || "")
    .replaceAll("{{package}}", cfg.package || "")
    .replaceAll("{{slug}}", cfg.slug || "")
    .replaceAll("{{developerId}}", String(cfg.developerId || DEVELOPER_ID))
    .replaceAll("{{homeUrl}}", CONSOLE_HOME)
    .replaceAll("{{appId}}", resolveAppId());
}

async function onAppId(appId) {
  cfg.playConsole = { ...(cfg.playConsole || {}), appId };
  saveConfig(slug, cfg);
  writeListingPlayConsole(slug, {
    appId,
    developerId: cfg.developerId || DEVELOPER_ID,
  });
}

async function main() {
  ensureProfileDir();
  console.log(`Replay ${flowPath} (${flow.steps?.length || 0} steps)`);
  console.log(`config: ${cfg.appName} / ${cfg.package}`);

  const needsAppId = JSON.stringify(flow).includes("{{appId}}");
  if (
    needsAppId &&
    !resolveAppId() &&
    !(flow.steps || []).some(
      (s) => s.op === "capture-app-id" || s.op === "find-existing-app",
    )
  ) {
    console.error(
      `Flow needs {{appId}} but configs/${slug}.json has no numeric playConsole.appId.\n` +
        `Run: npm run bootstrap -- --slug ${slug} --app-id <APP_ID>`,
    );
    process.exit(1);
  }

  const { browser, context, page } = await connectConsoleBrowser(chromium);
  page.setDefaultTimeout(25000);

  const runner = new FlowRunner(page, context, {
    getVar: (k) => {
      if (k === "package") return cfg.package || "";
      if (k === "appName") return cfg.appName || "";
      if (k === "slug") return cfg.slug || "";
      if (k === "appId") return resolveAppId();
      if (k === "homeUrl") return CONSOLE_HOME;
      if (k === "developerId") return String(cfg.developerId || DEVELOPER_ID);
      return "";
    },
    subst,
    onAppId,
    log: console.log,
    warn: console.warn,
  });

  try {
    await runner.run(flow.steps || []);
    console.log("Done — Chrome left open.");
  } finally {
    await browser.close().catch(() => {});
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
