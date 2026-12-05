#!/usr/bin/env node
/**
 * Replay create-app / declarations flows via CDP.
 * Prefers flows/<slug>.flow.json, else stable flows/_create.flow.json.
 * Substitutes {{appName}}, {{package}}, {{appId}} from configs/<slug>.json.
 */
import { chromium } from "playwright";
import fs from "node:fs";
import path from "node:path";
import {
  loadConfig,
  requireSlug,
  resolveFlowPath,
  parseArgs,
  ensureProfileDir,
  writeListingPlayConsole,
  saveConfig,
  DEVELOPER_ID,
  connectConsoleBrowser,
} from "./lib.mjs";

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
    .replaceAll("{{appId}}", resolveAppId());
}

function extractAppId(url) {
  const m = String(url).match(/\/app\/(\d+)(?:\/|$)/);
  return m ? m[1] : null;
}

async function main() {
  ensureProfileDir();
  console.log(`Replay ${flowPath} (${flow.steps?.length || 0} steps)`);
  console.log(`config: ${cfg.appName} / ${cfg.package}`);

  const needsAppId = JSON.stringify(flow).includes("{{appId}}");
  if (needsAppId && !resolveAppId() && !(flow.steps || []).some((s) => s.op === "capture-app-id")) {
    console.error(
      `Flow needs {{appId}} but configs/${slug}.json has no numeric playConsole.appId.\n` +
        `Run: npm run bootstrap -- --slug ${slug} --app-id <APP_ID>`,
    );
    process.exit(1);
  }

  const { browser, context, page: startPage } = await connectConsoleBrowser(chromium);
  let page = startPage;
  page.setDefaultTimeout(25000);

  try {
    for (const step of flow.steps || []) {
      const op = step.op;
      const name = subst(step.name);
      const value = subst(step.value);
      const xpath = step.xpath;
      if (typeof value === "string" && value.includes("{{")) {
        console.error(`Unresolved placeholder in step value: ${value}`);
        process.exit(1);
      }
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
        // Create often takes several seconds; also try dashboard link if still on form.
        for (let i = 0; i < 40 && !appId; i++) {
          await page.waitForTimeout(500);
          for (const p of context.pages()) {
            appId = extractAppId(p.url());
            if (appId) {
              page = p;
              break;
            }
          }
          if (!appId && i === 10) {
            const dash = page.getByRole("link", { name: /dashboard|tableau de bord/i }).first();
            if (await dash.isVisible().catch(() => false)) {
              await dash.click().catch(() => {});
              await page.waitForTimeout(1500);
            }
          }
        }
        if (!appId) {
          try {
            await page.waitForURL(/\/app\/\d+(?:\/|$)/, { timeout: 15000 });
            appId = extractAppId(page.url());
          } catch {
            /* still missing */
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
          console.error(`  appId not found — url=${page.url()}`);
          console.error(
            "  Create may not have submitted (duplicate package, disabled button, or wrong Créer click).",
          );
          console.error(
            `  Fix: open the app in Console, then: npm run bootstrap -- --slug ${slug} --app-id <APP_ID>`,
          );
          process.exit(1);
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
        // "Créer une application" / "Create app" appears twice (header + form submit).
        // Prefer xpath, else last matching button for the submit step.
        const isCreateSubmit =
          /cr[eé]er une application|create app/i.test(String(name || "")) &&
          Boolean(xpath);

        const act = async (loc) => {
          if (op === "check") {
            await loc.check({ force: true }).catch(() => loc.click());
          } else {
            await loc.click();
          }
        };

        if (isCreateSubmit && xpath) {
          const loc = page.locator(`xpath=${xpath}`);
          if (await loc.first().isVisible().catch(() => false)) {
            await act(loc.first());
            done = true;
          } else {
            // xpath drifted — take last Create/Créer button on the form page
            const buttons = page.getByRole("button", {
              name: /cr[eé]er une application|create app/i,
            });
            const n = await buttons.count().catch(() => 0);
            if (n > 0) {
              await act(buttons.nth(n - 1));
              done = true;
            }
          }
        }

        if (!done) {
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
              const count = await loc.count().catch(() => 0);
              if (count === 0) continue;
              // Ambiguous Create buttons without xpath: prefer last (bottom-bar submit)
              const target =
                count > 1 && /cr[eé]er une application|create app/i.test(raw)
                  ? loc.nth(count - 1)
                  : loc.first();
              if (await target.isVisible().catch(() => false)) {
                await act(target);
                done = true;
                break;
              }
            }
            if (done) break;
          }
        }
        if (!done && xpath) {
          const loc = page.locator(`xpath=${xpath}`);
          if (await loc.first().isVisible().catch(() => false)) {
            await act(loc.first());
            done = true;
          }
        }
        if (!done) console.warn(`  skip ${op}: ${name}`);
        // Create submit needs longer before URL flips to /app/<id>/
        const waitMs = isCreateSubmit ? 3000 : 800;
        await page.waitForTimeout(waitMs);
        if (isCreateSubmit) {
          await page
            .waitForURL(/\/app\/\d+(?:\/|$)/, { timeout: 45000 })
            .catch(() => {});
        }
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
