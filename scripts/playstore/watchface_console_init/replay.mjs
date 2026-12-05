#!/usr/bin/env node
/**
 * Parameterized headed replay for watchface Play Console init.
 *
 * Without a cleaned codegen recording, this opens Console with the persistent
 * profile, prints the checklist, and pauses at each major step so you can
 * click through (or refine selectors after a real recording).
 *
 * Usage:
 *   npm run replay -- --slug seasons
 *   npm run replay -- --slug seasons --until create-app
 *
 * After Create app, scrape appId from the URL and run bootstrap automatically
 * when --auto-bootstrap is set (default on).
 */
import { chromium } from "playwright";
import {
  loadConfig,
  saveConfig,
  writeListingPlayConsole,
  parseArgs,
  ensureProfileDir,
  PROFILE_DIR,
  CONSOLE_HOME,
  DEVELOPER_ID,
  RECORDINGS_DIR,
} from "./scripts/lib.mjs";
import fs from "node:fs";
import path from "node:path";
import readline from "node:readline/promises";
import { stdin as input, stdout as output } from "node:process";

const args = parseArgs(process.argv.slice(2));
const slug = args.slug || args._[0] || "seasons";
const until = args.until || "";
const autoBootstrap = args["auto-bootstrap"] !== false && args["no-auto-bootstrap"] !== true;
const headed = args.headless !== true;

const cfg = loadConfig(slug);
const codegenPath = path.join(RECORDINGS_DIR, `${slug}.codegen.spec.js`);

function extractAppId(url) {
  const m = String(url).match(/\/app\/(\d+)(?:\/|$)/);
  return m ? m[1] : null;
}

async function prompt(msg) {
  const rl = readline.createInterface({ input, output });
  try {
    await rl.question(`${msg}\n  [Enter to continue] `);
  } finally {
    rl.close();
  }
}

async function main() {
  console.log(`Replay init — ${cfg.appName} (${cfg.package})`);
  if (fs.existsSync(codegenPath)) {
    console.log(`Found codegen recording: ${codegenPath}`);
    console.log(
      "Tip: prefer refining that file into role/text locators, then call it from here.",
    );
  } else {
    console.log(
      `No ${path.basename(codegenPath)} yet — run ./record.sh --slug ${slug} first for a durable recording.`,
    );
    console.log("This replay will guide you step-by-step with pauses.\n");
  }

  ensureProfileDir();

  // Prefer real Chrome + strip automation switches. Still: never sign in here —
  // use ./login.sh first so the profile already has a Google session.
  const channel =
    process.env.PLAYWRIGHT_CHROME_CHANNEL ||
    (process.platform === "darwin" || process.platform === "linux"
      ? "chrome"
      : undefined);
  const context = await chromium.launchPersistentContext(PROFILE_DIR, {
    channel,
    headless: !headed,
    viewport: { width: 1400, height: 900 },
    ignoreDefaultArgs: ["--enable-automation"],
    args: ["--disable-blink-features=AutomationControlled"],
  });

  const page = context.pages()[0] || (await context.newPage());
  await page.goto(CONSOLE_HOME, { waitUntil: "domcontentloaded" });

  const steps = cfg.consoleSteps || [];
  for (const step of steps) {
    if (until && step.id === until) {
      console.log(`Stopping before step ${step.id} (--until ${until})`);
      break;
    }
    if (step.id === "listing-api" || step.id === "stop") {
      continue;
    }

    console.log(`\n=== ${step.id}: ${step.title} ===`);
    for (const action of step.actions || []) {
      console.log(`  • ${action}`);
    }

    if (step.id === "create-app") {
      // Best-effort: open Create app if the button is visible (EN UI).
      const createBtn = page.getByRole("button", { name: /create app/i });
      try {
        if (await createBtn.first().isVisible({ timeout: 5000 })) {
          console.log("Clicking Create app…");
          await createBtn.first().click();
        }
      } catch {
        console.log("Create app button not found — use the Console UI.");
      }

      // Fill app name if an obvious textbox is present.
      try {
        const nameBox = page.getByLabel(/app name/i).or(page.getByRole("textbox", { name: /app name/i }));
        if (await nameBox.first().isVisible({ timeout: 3000 })) {
          await nameBox.first().fill(cfg.appName);
        }
      } catch {
        /* human fills from checklist */
      }
    }

    await prompt(`Complete step "${step.id}" in the browser`);

    if (step.id === "capture-app-id" || step.id === "create-app") {
      let appId = extractAppId(page.url());
      if (!appId) {
        for (const p of context.pages()) {
          appId = extractAppId(p.url());
          if (appId) break;
        }
      }
      if (appId && autoBootstrap) {
        console.log(`Detected appId=${appId} — writing manifest…`);
        cfg.playConsole = { ...(cfg.playConsole || {}), appId };
        saveConfig(slug, cfg);
        const { manifestPath, playConsole } = writeListingPlayConsole(slug, {
          appId,
          developerId: cfg.developerId || DEVELOPER_ID,
        });
        console.log(`✓ ${manifestPath}`);
        console.log(`  ${playConsole.dashboard}`);
      } else if (!appId) {
        console.log(
          `No appId in URL yet. After create, run:\n  npm run bootstrap -- --slug ${slug} --app-id <APP_ID>`,
        );
      }
    }

    if (until && step.id === until) break;
  }

  console.log("\nBrowser left open for final checks. Close the window when done.");
  console.log(`Then: npm run listing -- --slug ${slug}`);
  await prompt("Press Enter to close the Playwright browser");
  await context.close();
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
