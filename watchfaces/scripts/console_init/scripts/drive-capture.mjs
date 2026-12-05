#!/usr/bin/env node
/**
 * Drive Play Console init with the persistent Chrome profile and capture a
 * replayable flow (role/text/css/xpath + values) to recordings/<slug>.flow.json.
 *
 * Usage:
 *   node scripts/drive-capture.mjs --slug <slug>
 *   node scripts/drive-capture.mjs --slug <slug> --dry-run   # open + snapshot only
 */
import { chromium } from "playwright";
import fs from "node:fs";
import path from "node:path";
import {
  loadConfig,
  requireSlug,
  saveConfig,
  writeListingPlayConsole,
  parseArgs,
  ensureProfileDir,
  PROFILE_DIR,
  RECORDINGS_DIR,
  DEVELOPER_ID,
  CONSOLE_HOME,
  connectConsoleBrowser,
} from "./lib.mjs";

const args = parseArgs(process.argv.slice(2));
const slug = requireSlug(args);
const dryRun = Boolean(args["dry-run"]);
const cfg = loadConfig(slug);

const flow = {
  slug: "{{slug}}",
  package: "{{package}}",
  appName: "{{appName}}",
  appId: "{{appId}}",
  recordedAt: new Date().toISOString(),
  startUrl: CONSOLE_HOME,
  notes:
    "Stable placeholders {{slug}}/{{package}}/{{appName}}/{{appId}}. Selectors prefer role/text; xpath fallback. Replay: ./replay.sh --slug <slug>",
  steps: [],
};

function placeholderizeUrl(url) {
  return String(url || "").replace(/\/app\/\d+(?=\/|$)/, "/app/{{appId}}");
}

function extractAppId(url) {
  const m = String(url).match(/\/app\/(\d+)(?:\/|$)/);
  return m ? m[1] : null;
}

async function xpathFor(el) {
  return el.evaluate((node) => {
    if (node.id) return `//*[@id="${node.id}"]`;
    const parts = [];
    while (node && node.nodeType === 1 && parts.length < 8) {
      let ix = 1;
      let sib = node.previousElementSibling;
      while (sib) {
        if (sib.nodeName === node.nodeName) ix++;
        sib = sib.previousElementSibling;
      }
      parts.unshift(`${node.nodeName.toLowerCase()}[${ix}]`);
      node = node.parentElement;
    }
    return "//" + parts.join("/");
  });
}

async function record(page, step) {
  const entry = {
    at: new Date().toISOString(),
    url: placeholderizeUrl(page.url()),
    ...step,
  };
  if (typeof entry.value === "string") {
    entry.value = placeholderizeUrl(entry.value);
  }
  if (typeof entry.url === "string") {
    entry.url = placeholderizeUrl(entry.url);
  }
  flow.steps.push(entry);
  console.log(`● ${entry.op}${entry.name ? ` ${entry.name}` : ""}${entry.value != null ? ` = ${JSON.stringify(entry.value)}` : ""}`);
  return entry;
}

async function dumpInteresting(page, label) {
  const info = await page.evaluate(() => {
    const btns = [...document.querySelectorAll("button, a[role=button], [role=button]")]
      .slice(0, 40)
      .map((b) => (b.innerText || b.getAttribute("aria-label") || "").trim().slice(0, 80))
      .filter(Boolean);
    const inputs = [...document.querySelectorAll("input, textarea, [role=textbox], [role=radio], [role=checkbox]")]
      .slice(0, 40)
      .map((el) => ({
        tag: el.tagName,
        type: el.getAttribute("type"),
        role: el.getAttribute("role"),
        name: el.getAttribute("name") || el.getAttribute("aria-label") || el.getAttribute("placeholder") || "",
        text: (el.labels && el.labels[0] && el.labels[0].innerText) || "",
      }));
    return { title: document.title, btns, inputs, href: location.href };
  });
  const out = path.join(RECORDINGS_DIR, `${slug}.snap-${label}.json`);
  fs.mkdirSync(RECORDINGS_DIR, { recursive: true });
  fs.writeFileSync(out, JSON.stringify(info, null, 2));
  console.log(`  snapshot → ${out} (${info.btns.length} buttons)`);
  return info;
}

async function clickByText(page, patterns, meta = {}) {
  const list = Array.isArray(patterns) ? patterns : [patterns];
  for (const p of list) {
    const re = typeof p === "string" ? new RegExp(p, "i") : p;
    const locators = [
      page.getByRole("button", { name: re }),
      page.getByRole("link", { name: re }),
      page.getByText(re, { exact: false }),
    ];
    for (const loc of locators) {
      try {
        const first = loc.first();
        if (await first.isVisible({ timeout: 2000 })) {
          const handle = await first.elementHandle();
          const xp = handle ? await xpathFor(handle) : null;
          await first.click({ timeout: 10000 });
          await record(page, {
            op: "click",
            name: String(p),
            strategy: "role/text",
            xpath: xp,
            ...meta,
          });
          return true;
        }
      } catch {
        /* try next */
      }
    }
  }
  return false;
}

async function fillByLabel(page, labelPatterns, value, meta = {}) {
  const list = Array.isArray(labelPatterns) ? labelPatterns : [labelPatterns];
  for (const p of list) {
    const re = typeof p === "string" ? new RegExp(p, "i") : p;
    const candidates = [
      page.getByLabel(re),
      page.getByRole("textbox", { name: re }),
      page.getByPlaceholder(re),
    ];
    for (const loc of candidates) {
      try {
        const first = loc.first();
        if (await first.isVisible({ timeout: 2000 })) {
          const handle = await first.elementHandle();
          const xp = handle ? await xpathFor(handle) : null;
          await first.fill(String(value));
          await record(page, {
            op: "fill",
            name: String(p),
            value: String(value),
            strategy: "label/textbox",
            xpath: xp,
            ...meta,
          });
          return true;
        }
      } catch {
        /* next */
      }
    }
  }
  return false;
}

async function selectRadioByText(page, patterns, meta = {}) {
  return clickByText(page, patterns, { ...meta, control: "radio/option" });
}

function saveFlow() {
  fs.mkdirSync(RECORDINGS_DIR, { recursive: true });
  const out = path.join(RECORDINGS_DIR, `${slug}.flow.json`);
  fs.writeFileSync(out, `${JSON.stringify(flow, null, 2)}\n`);
  console.log(`\n✓ flow saved → ${out} (${flow.steps.length} steps)`);
  return out;
}

async function main() {
  ensureProfileDir();
  fs.mkdirSync(RECORDINGS_DIR, { recursive: true });

  console.log(`Drive+capture ${cfg.appName} (${cfg.package})`);
  console.log(`profile: ${PROFILE_DIR}`);
  if (dryRun) console.log("DRY RUN — no Create app submit");

  ensureProfileDir();
  const { browser, context, page } = await connectConsoleBrowser(chromium);
  page.setDefaultTimeout(20000);

  try {
    await page.goto(CONSOLE_HOME, { waitUntil: "domcontentloaded" });
    await record(page, { op: "goto", value: CONSOLE_HOME });
    await page.waitForTimeout(2500);
    await dumpInteresting(page, "01-app-list");

    if (/accounts\.google\.com/.test(page.url())) {
      throw new Error(
        "Still on Google sign-in. Finish login in the Chrome window from ./login.sh, then retry --drive.",
      );
    }

    // If already on an app, go to all apps
    if (/\/app\/\d+/.test(page.url())) {
      await page.goto(CONSOLE_HOME, { waitUntil: "domcontentloaded" });
      await page.waitForTimeout(2000);
    }

    // Detect if Seasons already exists
    const existing = page.getByText(/Genart Seasons/i).first();
    if (await existing.isVisible({ timeout: 3000 }).catch(() => false)) {
      console.log("Genart Seasons already listed — opening it");
      await existing.click();
      await record(page, { op: "click", name: "Genart Seasons (existing)" });
      await page.waitForTimeout(3000);
      const appId = extractAppId(page.url());
      if (appId) {
        flow.appId = appId;
        cfg.playConsole = { ...(cfg.playConsole || {}), appId };
        saveConfig(slug, cfg);
        writeListingPlayConsole(slug, { appId, developerId: cfg.developerId || DEVELOPER_ID });
        await record(page, { op: "capture-app-id", value: appId });
      }
      saveFlow();
      console.log("App already exists; flow saved. Leaving Chrome open.");
      await browser.close().catch(() => {}); // disconnect CDP only
      return;
    }

    // Create app
    const created = await clickByText(page, [
      "^Create app$",
      "Create app",
      "Créer une application",
      "Créer une appli",
    ]);
    if (!created) {
      await dumpInteresting(page, "02-no-create-btn");
      throw new Error("Could not find Create app button — check login / Console language");
    }
    await page.waitForTimeout(2000);
    await dumpInteresting(page, "03-create-dialog");

    // App name
    const filledName = await fillByLabel(page, [
      "App name",
      "Nom de l.?application",
      "Nom de l'application",
    ], cfg.appName, { value: "{{appName}}" });
    if (!filledName) {
      const tb = page.getByRole("textbox").first();
      if (await tb.isVisible().catch(() => false)) {
        const handle = await tb.elementHandle();
        await tb.fill(cfg.appName);
        await record(page, {
          op: "fill",
          name: "textbox[0] fallback",
          value: "{{appName}}",
          xpath: handle ? await xpathFor(handle) : null,
        });
      }
    }

    // Package name (required on current Console)
    await fillByLabel(page, [
      "App package name",
      "Nom du package",
      "package",
    ], cfg.package, { value: "{{package}}" });
    await clickByText(page, [
      "Check availability",
      "Vérifier la disponibilité",
    ]);
    await page.waitForTimeout(2000);

    // App or game → App / Appli
    const appRadio = page.getByRole("radio", { name: /^(App|Appli|Application)$/i });
    if (await appRadio.first().isVisible().catch(() => false)) {
      const handle = await appRadio.first().elementHandle();
      await appRadio.first().check({ force: true }).catch(() => appRadio.first().click());
      await record(page, {
        op: "click",
        name: "radio Appli",
        strategy: "role=radio",
        xpath: handle ? await xpathFor(handle) : null,
      });
    } else {
      await selectRadioByText(page, ["^Appli$", "^App$"]);
    }

    // Free or paid → Paid / Payant
    const paidRadio = page.getByRole("radio", { name: /^(Paid|Payant)$/i });
    if (await paidRadio.first().isVisible().catch(() => false)) {
      const handle = await paidRadio.first().elementHandle();
      await paidRadio.first().check({ force: true }).catch(() => paidRadio.first().click());
      await record(page, {
        op: "click",
        name: "radio Payant",
        strategy: "role=radio",
        xpath: handle ? await xpathFor(handle) : null,
      });
    } else {
      await selectRadioByText(page, ["^Paid$", "^Payant$"]);
    }

    // Declarations checkboxes — click all unchecked required policy checkboxes in dialog
    const checks = page.getByRole("checkbox");
    const n = await checks.count();
    for (let i = 0; i < n; i++) {
      const c = checks.nth(i);
      if (!(await c.isVisible().catch(() => false))) continue;
      const checked = await c.isChecked().catch(() => false);
      if (!checked) {
        const handle = await c.elementHandle();
        await c.check({ force: true }).catch(async () => c.click());
        await record(page, {
          op: "check",
          name: `checkbox[${i}]`,
          xpath: handle ? await xpathFor(handle) : null,
        });
      }
    }

    await dumpInteresting(page, "04-before-create-submit");

    if (dryRun) {
      console.log("DRY RUN stop before Create app submit");
      saveFlow();
      await browser.close().catch(() => {});
      return;
    }

    // Submit create
    const submitted = await clickByText(page, [
      "^Create app$",
      "Create app",
      "Créer une application",
      "Créer",
    ]);
    if (!submitted) {
      // primary button in dialog
      const primary = page.locator("button").filter({ hasText: /create|créer/i }).last();
      if (await primary.isVisible().catch(() => false)) {
        const handle = await primary.elementHandle();
        await primary.click();
        await record(page, {
          op: "click",
          name: "Create app (last matching button)",
          xpath: handle ? await xpathFor(handle) : null,
        });
      } else {
        throw new Error("Create app submit button not found");
      }
    }

    await page.waitForTimeout(5000);
    await dumpInteresting(page, "05-after-create");

    let appId = extractAppId(page.url());
    for (let i = 0; i < 10 && !appId; i++) {
      await page.waitForTimeout(1000);
      appId = extractAppId(page.url());
      for (const p of context.pages()) {
        appId = extractAppId(p.url()) || appId;
      }
    }

    if (!appId) {
      // try dashboard link
      const dash = page.getByRole("link", { name: /dashboard|tableau/i }).first();
      if (await dash.isVisible().catch(() => false)) {
        await dash.click();
        await page.waitForTimeout(2000);
        appId = extractAppId(page.url());
      }
    }

    if (appId) {
      flow.appId = "{{appId}}";
      await record(page, { op: "capture-app-id" });
      cfg.playConsole = { ...(cfg.playConsole || {}), appId };
      saveConfig(slug, cfg);
      const { manifestPath, playConsole } = writeListingPlayConsole(slug, {
        appId,
        developerId: cfg.developerId || DEVELOPER_ID,
      });
      console.log(`✓ appId=${appId}`);
      console.log(`  ${playConsole.dashboard}`);
      console.log(`  manifest ${manifestPath}`);
    } else {
      console.warn("⚠ appId not detected — copy from URL and run npm run bootstrap");
    }

    // Best-effort: open App content overview for declarations (human/follow-up replay steps)
    if (appId) {
      const contentUrl = `https://play.google.com/console/u/0/developers/${cfg.developerId || DEVELOPER_ID}/app/${appId}/app-content/overview`;
      await page.goto(contentUrl, { waitUntil: "domcontentloaded" });
      await record(page, {
        op: "goto",
        value: `https://play.google.com/console/u/0/developers/${cfg.developerId || DEVELOPER_ID}/app/{{appId}}/app-content/overview`,
        name: "app-content",
      });
      await page.waitForTimeout(2500);
      await dumpInteresting(page, "06-app-content");

      // Store listing contact / privacy if present on main store settings
      const storeUrl = `https://play.google.com/console/u/0/developers/${cfg.developerId || DEVELOPER_ID}/app/${appId}/main-store-listing`;
      await page.goto(storeUrl, { waitUntil: "domcontentloaded" });
      await record(page, {
        op: "goto",
        value: `https://play.google.com/console/u/0/developers/${cfg.developerId || DEVELOPER_ID}/app/{{appId}}/main-store-listing`,
        name: "store-listing",
      });
      await page.waitForTimeout(2000);
      await dumpInteresting(page, "07-store-listing");
    }

    // Append declarative answers as documentation steps (for human/replay guidance)
    flow.declarationAnswers = cfg.declarations;
    flow.contact = cfg.contact;
    flow.nextManualOrReplay = [
      "Complete App content: trader, IARC, data safety (no collection), ads=no, advertising id=no, health=no",
      "npm run listing -- --slug {{slug}}",
    ];

    saveFlow();
    console.log("\nDone — Chrome left open (CDP disconnect only).");
  } catch (err) {
    console.error(err);
    await dumpInteresting(page, "error").catch(() => {});
    saveFlow();
    throw err;
  } finally {
    // Disconnect Playwright from CDP; do not quit the user's Chrome.
    await browser.close().catch(() => {});
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
