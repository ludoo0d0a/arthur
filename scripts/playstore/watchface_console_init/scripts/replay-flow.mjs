#!/usr/bin/env node
/**
 * Replay flows/<slug>.flow.json (or recordings/<slug>.flow.json) via CDP.
 * Substitutes {{appName}}, {{package}}, {{appId}} from configs/<slug>.json.
 */
import { chromium } from "playwright";
import fs from "node:fs";
import path from "node:path";
import {
  loadConfig,
  parseArgs,
  ensureProfileDir,
  RECORDINGS_DIR,
  INIT_ROOT,
  writeListingPlayConsole,
  saveConfig,
  DEVELOPER_ID,
  connectConsoleBrowser,
} from "./lib.mjs";

const args = parseArgs(process.argv.slice(2));
const slug = args.slug || "seasons";
const cfg = loadConfig(slug);

function resolveFlowPath() {
  if (args.flow) return path.resolve(String(args.flow));
  const candidates = [
    path.join(INIT_ROOT, "flows", `${slug}.flow.json`),
    path.join(RECORDINGS_DIR, `${slug}.flow.json`),
  ];
  for (const p of candidates) {
    if (fs.existsSync(p)) return p;
  }
  return null;
}

const flowPath = resolveFlowPath();
if (!flowPath) {
  console.error(`Missing flow for ${slug} under flows/ or recordings/`);
  console.error(`Capture with: ./record.sh --slug ${slug} --drive`);
  process.exit(1);
}

const flow = JSON.parse(fs.readFileSync(flowPath, "utf8"));

function subst(s) {
  if (s == null) return s;
  return String(s)
    .replaceAll("{{appName}}", cfg.appName)
    .replaceAll("{{package}}", cfg.package)
    .replaceAll("{{slug}}", cfg.slug)
    .replaceAll(
      "{{appId}}",
      cfg.playConsole?.appId || flow.appId || "",
    );
}

function extractAppId(url) {
  const m = String(url).match(/\/app\/(\d+)(?:\/|$)/);
  return m ? m[1] : null;
}

async function main() {
  ensureProfileDir();
  console.log(`Replay ${flowPath} (${flow.steps?.length || 0} steps)`);
  console.log(`config: ${cfg.appName} / ${cfg.package}`);

  const { browser, context, page: startPage } = await connectConsoleBrowser(chromium);
  let page = startPage;
  page.setDefaultTimeout(25000);

  try {
    for (const step of flow.steps || []) {
      const op = step.op;
      const name = subst(step.name);
      const value = subst(step.value);
      const xpath = step.xpath;
      console.log(`→ ${op} ${name || ""} ${value != null && op !== "goto" ? value : ""}`);

      if (op === "goto") {
        const url = subst(value);
        await page.goto(url, { waitUntil: "domcontentloaded" });
        await page.waitForTimeout(1500);
        continue;
      }

      if (op === "section") {
        // informational marker from declarations recorder
        continue;
      }

      if (op === "uncheck") {
        // best-effort via name/xpath like check but uncheck
        let done = false;
        if (xpath) {
          const loc = page.locator(`xpath=${xpath}`);
          if (await loc.first().isVisible().catch(() => false)) {
            await loc.first().uncheck({ force: true }).catch(() => loc.first().click());
            done = true;
          }
        }
        if (!done) console.warn(`  skip uncheck: ${name}`);
        continue;
      }

      if (op === "capture-app-id") {
        let appId = value || extractAppId(page.url());
        if (!appId) {
          for (let i = 0; i < 20 && !appId; i++) {
            await page.waitForTimeout(500);
            for (const p of context.pages()) {
              appId = extractAppId(p.url());
              if (appId) {
                page = p;
                break;
              }
            }
          }
        }
        if (appId) {
          cfg.playConsole = { ...(cfg.playConsole || {}), appId };
          saveConfig(slug, cfg);
          writeListingPlayConsole(slug, {
            appId,
            developerId: cfg.developerId || DEVELOPER_ID,
          });
          console.log(`  appId=${appId}`);
        } else {
          console.warn("  appId not found");
        }
        continue;
      }

      if (op === "fill") {
        let done = false;
        const labels = [name, ...(step.alts || [])].filter(Boolean);
        for (const label of labels) {
          const re = new RegExp(label.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"), "i");
          const loc = page.getByLabel(re).or(page.getByRole("textbox", { name: re }));
          if (await loc.first().isVisible().catch(() => false)) {
            await loc.first().fill(String(value));
            done = true;
            break;
          }
        }
        if (!done && xpath) {
          const loc = page.locator(`xpath=${xpath}`);
          if (await loc.first().isVisible().catch(() => false)) {
            await loc.first().fill(String(value));
            done = true;
          }
        }
        if (!done) console.warn(`  skip fill: ${name}`);
        continue;
      }

      if (op === "click" || op === "check") {
        let done = false;
        const names = [name, ...(step.alts || [])].filter(Boolean);
        for (const n of names) {
          const raw = String(n).replace(/^radio\s+/i, "");
          const re = new RegExp(`^${raw.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}$`, "i");
          const locs = [
            page.getByRole("radio", { name: re }),
            page.getByRole("button", { name: new RegExp(raw, "i") }),
            page.getByRole("link", { name: new RegExp(raw, "i") }),
            page.getByRole("checkbox", { name: new RegExp(raw, "i") }),
            page.getByText(new RegExp(raw, "i")),
          ];
          for (const loc of locs) {
            if (await loc.first().isVisible().catch(() => false)) {
              if (op === "check") {
                await loc.first().check({ force: true }).catch(() => loc.first().click());
              } else {
                await loc.first().click();
              }
              done = true;
              break;
            }
          }
          if (done) break;
        }
        if (!done && xpath) {
          const loc = page.locator(`xpath=${xpath}`);
          if (await loc.first().isVisible().catch(() => false)) {
            if (op === "check") {
              await loc.first().check({ force: true }).catch(() => loc.first().click());
            } else {
              await loc.first().click();
            }
            done = true;
          }
        }
        if (!done) console.warn(`  skip ${op}: ${name}`);
        await page.waitForTimeout(800);
        continue;
      }

      console.warn(`  unknown op ${op}`);
    }

    console.log("Done — Chrome left open.");
  } finally {
    await browser.close().catch(() => {});
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
