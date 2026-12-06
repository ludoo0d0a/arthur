#!/usr/bin/env node
/**
 * Live fill of Play Console store-settings:
 *   category (Personnalisation) + contact email / website (+ optional privacy URL field).
 *
 *   node scripts/fill-store-settings.mjs --slug futurist
 */
import path from "node:path";
import { pathToFileURL } from "node:url";
import { chromium } from "playwright";
import {
  loadConfig,
  requireSlug,
  parseArgs,
  saveConfig,
  connectConsoleBrowser,
  DEVELOPER_ID,
} from "./lib.mjs";

const args = parseArgs(process.argv.slice(2));

async function sleep(page, ms = 1000) {
  await page.waitForTimeout(ms);
}

function storeSettingsUrl(cfg) {
  const appId = cfg.playConsole?.appId;
  const dev = cfg.developerId || DEVELOPER_ID;
  if (!appId) throw new Error("Missing playConsole.appId");
  return `https://play.google.com/console/u/0/developers/${dev}/app/${appId}/store-settings`;
}

async function clickModifierNear(page, headingRe) {
  // Prefer the Modifier button in the section that matches the heading.
  const heading = page.getByText(headingRe).first();
  if (await heading.isVisible().catch(() => false)) {
    const section = heading.locator(
      "xpath=ancestor::*[self::console-section or self::section or contains(@class,'section')][1]",
    );
    const btn = section.getByRole("button", { name: /^Modifier$/i }).first();
    if (await btn.isVisible().catch(() => false)) {
      await btn.click();
      return true;
    }
  }
  return false;
}

async function selectCategory(page, label) {
  const dd = page.locator('[debug-id="category-dropdown"]');
  await dd.click({ timeout: 10000 });
  await sleep(page, 600);
  const opt = page.getByRole("option", { name: new RegExp(`^${label}$`, "i") }).first();
  if (await opt.isVisible().catch(() => false)) {
    await opt.click();
  } else {
    await page.getByText(label, { exact: true }).first().click();
  }
  await sleep(page, 500);
}

async function fillContact(page, { email, website }) {
  // Fields may be labeled or use placeholder / nearby text
  const emailBox = page
    .getByRole("textbox", { name: /e-?mail|courriel|email/i })
    .or(page.locator('input[type=email]'))
    .first();
  if (await emailBox.isVisible().catch(() => false)) {
    await emailBox.fill(email);
  }
  const webBox = page
    .getByRole("textbox", { name: /site web|website|site internet/i })
    .or(page.locator('input[type=url]'))
    .first();
  if (await webBox.isVisible().catch(() => false)) {
    await webBox.fill(website);
  } else {
    // fallback: second text input in the contact dialog
    const texts = page.locator('input[type=text], input[type=url], input:not([type])');
    const n = await texts.count();
    for (let i = 0; i < n; i++) {
      const el = texts.nth(i);
      if (!(await el.isVisible().catch(() => false))) continue;
      const near = await el.evaluate((node) => {
        const root = node.closest("label, .form-row, material-input, div") || node.parentElement;
        return (root?.innerText || "").toLowerCase();
      });
      if (/site|web|http/.test(near)) {
        await el.fill(website);
        break;
      }
    }
  }
}

/**
 * @param {object} opts
 * @param {string} [opts.slug]
 * @param {object} [opts.cfg]
 * @param {import('playwright').Page} [opts.page]
 * @param {import('playwright').Browser} [opts.browser]
 * @param {boolean} [opts.keepOpen]
 */
export async function runStoreSettings({
  slug: slugArg,
  cfg: cfgArg,
  page = null,
  browser = null,
  keepOpen = false,
} = {}) {
  const slug = slugArg || requireSlug(args);
  let cfg = cfgArg || loadConfig(slug);
  const category =
    cfg.storeSettings?.categoryLabel ||
    cfg.declarations?.categoryLabel ||
    "Personnalisation";
  // Config may store PERSONALIZATION — map common codes
  const categoryLabel =
    /PERSONALIZATION/i.test(String(cfg.category || cfg.storeSettings?.category || ""))
      ? "Personnalisation"
      : category;
  const email = cfg.storeSettings?.email || cfg.contact?.email;
  const website = cfg.storeSettings?.website || cfg.contact?.website;
  if (!email || !website) {
    throw new Error("store-settings needs contact.email and contact.website in config");
  }

  let owns = false;
  let b = browser;
  let p = page;
  if (!p) {
    const conn = await connectConsoleBrowser(chromium);
    b = conn.browser;
    p = conn.context.pages().find((x) => /play\.google\.com\/console/.test(x.url())) || conn.page;
    await p.bringToFront();
    p.setDefaultTimeout(30000);
    owns = true;
  }

  try {
    const url = storeSettingsUrl(cfg);
    console.log(`→ store-settings ${url}`);
    await p.goto(url, { waitUntil: "domcontentloaded", timeout: 60000 });
    await sleep(p, 2500);

    // --- Category ---
    console.log(`→ category ${categoryLabel}`);
    if (!(await clickModifierNear(p, /Catégorie de votre application|App category/i))) {
      await p.getByRole("button", { name: /^Modifier$/i }).first().click();
    }
    await sleep(p, 1000);
    await selectCategory(p, categoryLabel);
    const saveCat = p.getByRole("button", { name: /^Enregistrer$|^Save$/i }).first();
    await saveCat.click();
    await sleep(p, 2000);
    // dialog should close
    console.log("  category saved");

    // --- Contact ---
    console.log(`→ contact ${email} / ${website}`);
    if (!(await clickModifierNear(p, /Coordonnées|Store listing contact|Contact details/i))) {
      // second Modifier on the page
      const mods = p.getByRole("button", { name: /^Modifier$/i });
      const count = await mods.count();
      await mods.nth(Math.min(1, count - 1)).click();
    }
    await sleep(p, 1000);
    await fillContact(p, { email, website });
    const saveContact = p.getByRole("button", { name: /^Enregistrer$|^Save$/i }).first();
    await saveContact.click();
    await sleep(p, 2000);
    console.log("  contact saved");

    // Verify
    await p.goto(url, { waitUntil: "domcontentloaded" });
    await sleep(p, 2500);
    const body = await p.locator("body").innerText();
    const categoryOk = new RegExp(categoryLabel, "i").test(body) && !/Non sélectionnés/i.test(
      body.split(/Tags|Coordonnées|Contact/i)[0] || body,
    );
    const emailOk = body.includes(email);
    const websiteOk = body.includes(website.replace(/^https?:\/\//, "")) || body.includes(website);
    console.log(`  verify categoryOk=${categoryOk} emailOk=${emailOk} websiteOk=${websiteOk}`);
    if (!categoryOk || !emailOk || !websiteOk) {
      throw new Error(
        `store-settings incomplete after save (categoryOk=${categoryOk} emailOk=${emailOk} websiteOk=${websiteOk})`,
      );
    }

    cfg = {
      ...cfg,
      storeSettings: {
        ...(cfg.storeSettings || {}),
        category: cfg.category || "PERSONALIZATION",
        categoryLabel,
        email,
        website,
        privacyPolicyUrl: cfg.contact?.privacyPolicyUrl || cfg.storeSettings?.privacyPolicyUrl,
        status: "set",
      },
    };
    saveConfig(slug, cfg);
    return { cfg, page: p, browser: b, categoryOk, emailOk, websiteOk };
  } finally {
    if (owns && !keepOpen && b) await b.close().catch(() => {});
  }
}

const isMain =
  Boolean(process.argv[1]) &&
  import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href;

if (isMain) {
  runStoreSettings({ slug: requireSlug(args), keepOpen: false }).catch((e) => {
    console.error(e);
    process.exit(1);
  });
}
