#!/usr/bin/env node
/**
 * Continue/fix declarations using known deep links; append to declarations flow.
 */
import { chromium } from "playwright";
import fs from "node:fs";
import path from "node:path";
import {
  loadConfig,
  requireSlug,
  parseArgs,
  connectConsoleBrowser,
  RECORDINGS_DIR,
  INIT_ROOT,
  DEVELOPER_ID,
} from "./lib.mjs";

const args = parseArgs(process.argv.slice(2));
const slug = requireSlug(args);
const cfg = loadConfig(slug);
const appId = cfg.playConsole.appId;
const dev = cfg.developerId || DEVELOPER_ID;
const base = `https://play.google.com/console/u/0/developers/${dev}/app/${appId}`;
const flowPath = path.join(INIT_ROOT, "flows", `${slug}.declarations.flow.json`);
const flow = fs.existsSync(flowPath)
  ? JSON.parse(fs.readFileSync(flowPath, "utf8"))
  : { slug, appId, kind: "declarations", steps: [] };
flow.continuedAt = new Date().toISOString();

const privacyUrl = cfg.contact?.privacyPolicyUrl || "https://arthur.geoking.fr/privacy.html";
const email = cfg.declarations?.contentRating?.iarcEmail || cfg.contact?.email;

async function xpathFor(handle) {
  if (!handle) return null;
  return handle.evaluate((node) => {
    if (node.id) return `//*[@id="${node.id}"]`;
    const parts = [];
    while (node && node.nodeType === 1 && parts.length < 14) {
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

function save() {
  fs.writeFileSync(flowPath, JSON.stringify(flow, null, 2) + "\n");
}

async function rec(page, step) {
  flow.steps.push({ at: new Date().toISOString(), url: page.url(), ...step });
  console.log(`● ${step.op} ${step.name || step.section || ""} ${step.value ?? ""}`);
  save();
}

async function sleep(page, ms = 1500) {
  await page.waitForTimeout(ms);
}

async function snap(page, label) {
  const info = await page.evaluate(() => ({
    href: location.href,
    text: document.body.innerText.slice(0, 3500),
    buttons: [...document.querySelectorAll("button")]
      .map((b) => b.innerText.trim().replace(/\s+/g, " "))
      .filter(Boolean)
      .slice(0, 40),
  }));
  fs.writeFileSync(path.join(RECORDINGS_DIR, `decl2-${label}.json`), JSON.stringify(info, null, 2));
  return info;
}

async function clickName(page, re, meta = {}) {
  const patterns = Array.isArray(re) ? re : [re];
  for (const p of patterns) {
    const rx = typeof p === "string" ? new RegExp(p, "i") : p;
    for (const loc of [
      page.getByRole("radio", { name: rx }),
      page.getByRole("button", { name: rx }),
      page.getByRole("link", { name: rx }),
      page.getByText(rx, { exact: true }),
      page.getByText(rx),
    ]) {
      try {
        if (await loc.first().isVisible({ timeout: 1000 })) {
          const handle = await loc.first().elementHandle();
          await loc.first().click();
          await rec(page, { op: "click", name: String(p), xpath: await xpathFor(handle), ...meta });
          return true;
        }
      } catch {
        /* next */
      }
    }
  }
  return false;
}

/** Click Oui/Non by visible label text next to radio (FR Console). */
async function clickOuiNon(page, wantYes, meta = {}) {
  const label = wantYes ? /^Oui$/i : /^Non$/i;
  // Prefer exact text node click then radio
  if (await clickName(page, label, meta)) return true;
  const idx = wantYes ? 0 : 1;
  const radios = page.getByRole("radio");
  if ((await radios.count()) > idx) {
    const r = radios.nth(idx);
    const handle = await r.elementHandle();
    await r.check({ force: true }).catch(() => r.click({ force: true }));
    await rec(page, {
      op: "click",
      name: wantYes ? "radio Oui" : "radio Non",
      xpath: await xpathFor(handle),
      ...meta,
    });
    return true;
  }
  return false;
}

async function saveBtn(page, meta = {}) {
  return clickName(page, [/^Enregistrer$/, /^Save$/, /^Soumettre$/, /^Submit$/], meta);
}

async function nextBtn(page, meta = {}) {
  return clickName(page, [/^Suivant$/, /^Next$/, /^Continuer$/, /^Continue$/], meta);
}

async function fill(page, labelRe, value, meta = {}) {
  const loc = page.getByLabel(labelRe).or(page.getByRole("textbox", { name: labelRe }));
  if (await loc.first().isVisible().catch(() => false)) {
    const handle = await loc.first().elementHandle();
    await loc.first().fill(String(value));
    await rec(page, { op: "fill", name: String(labelRe), value: String(value), xpath: await xpathFor(handle), ...meta });
    return true;
  }
  return false;
}

async function run(page, section, pathOrUrl, fn) {
  const url = pathOrUrl.startsWith("http") ? pathOrUrl : `${base}/${pathOrUrl}`;
  console.log(`\n=== ${section} === ${url}`);
  await page.goto(url, { waitUntil: "domcontentloaded", timeout: 60000 });
  await rec(page, { op: "goto", value: url, name: section });
  await sleep(page, 2500);
  // redirected home = bad path
  if (/\/developers\/\d+\/home$/.test(page.url()) || !page.url().includes(String(appId))) {
    console.warn(`  skip bad navigation → ${page.url()}`);
    return false;
  }
  await snap(page, section);
  await fn(page);
  await sleep(page, 1500);
  return true;
}

async function discoverFromOverview(page) {
  await page.goto(`${base}/app-content/overview`, { waitUntil: "domcontentloaded" });
  await sleep(page, 3000);
  const found = {};
  const btns = page.getByRole("button", { name: /Commencer la déclaration|Start declaration|Gérer|Manage/i });
  const n = await btns.count();
  console.log(`Discover: ${n} buttons`);
  for (let i = 0; i < n; i++) {
    await page.goto(`${base}/app-content/overview`, { waitUntil: "domcontentloaded" });
    await sleep(page, 2000);
    const b = page.getByRole("button", { name: /Commencer la déclaration|Start declaration|Gérer|Manage/i }).nth(i);
    if (!(await b.isVisible().catch(() => false))) continue;
    const hint = await b.evaluate((el) => {
      let root = el;
      for (let k = 0; k < 8 && root; k++) {
        const lines = (root.innerText || "").split("\n").map((s) => s.trim()).filter(Boolean);
        const cand = lines.find(
          (t) =>
            t.length > 3 &&
            t.length < 70 &&
            !/Commencer|Start|Gérer|Manage|Conséquences|En savoir|Attention|Traitée/i.test(t),
        );
        if (cand) return cand;
        root = root.parentElement;
      }
      return `btn${i}`;
    });
    await b.click();
    await sleep(page, 2500);
    found[hint] = page.url();
    console.log(`  ${hint} → ${page.url()}`);
    await rec(page, { op: "discover", name: hint, value: page.url() });
  }
  fs.writeFileSync(path.join(RECORDINGS_DIR, "decl-discovered-urls.json"), JSON.stringify(found, null, 2));
  return found;
}

async function main() {
  const { browser, context, page: p0 } = await connectConsoleBrowser(chromium);
  const page = context.pages().find((p) => /play\.google\.com\/console/.test(p.url())) || p0;
  await page.bringToFront();
  page.setDefaultTimeout(30000);
  fs.mkdirSync(RECORDINGS_DIR, { recursive: true });

  try {
    // 1) App access — Non (not restricted) + Enregistrer
    await run(page, "app-access", "app-content/testing-credentials", async (page) => {
      await clickOuiNon(page, false, { section: "app-access" });
      await sleep(page, 500);
      await saveBtn(page, { section: "app-access" });
      await sleep(page, 2000);
    });

    // 2) Discover remaining deep links from overview
    const discovered = await discoverFromOverview(page);

    // Map known FR titles → handlers
    const handlers = [
      {
        match: /classification|content rating|iarc/i,
        section: "content-rating",
        fn: async (page) => {
          await fill(page, /e-?mail|courriel/i, email, { section: "content-rating" });
          await clickName(page, [/Commencer|Start questionnaire|Continuer|Continue|Suivant|Next/i], {
            section: "content-rating",
          });
          await sleep(page, 2000);
          await clickName(page, [/tous les autres/i, /all other/i, /^Other$/i], { section: "content-rating" });
          for (let i = 0; i < 35; i++) {
            const body = await page.locator("body").innerText();
            await snap(page, `rating-${i}`);
            if (/ESRB|PEGI|classification attribuée|rating assigned/i.test(body)) {
              await saveBtn(page, { section: "content-rating" });
              await clickName(page, [/Confirmer|Confirm|Terminer|Done/i], { section: "content-rating" });
              break;
            }
            if (/violence|sexe|sexual|drogue|drug|arme|weapon|terrori|généré|user.generated|achat|purchase|localisation|location|alcool|alcohol|tabac|tobacco/i.test(body)) {
              await clickOuiNon(page, false, { section: "content-rating" });
            }
            if (!(await nextBtn(page, { section: "content-rating" }))) {
              await saveBtn(page, { section: "content-rating" });
              break;
            }
            await sleep(page, 1000);
          }
        },
      },
      {
        match: /cible|target/i,
        section: "target",
        fn: async (page) => {
          await clickName(page, [/18\s*\+/, /18\s*et plus/i], { section: "target" });
          // checkboxes
          const boxes = page.getByRole("checkbox");
          for (let i = 0; i < (await boxes.count()); i++) {
            const c = boxes.nth(i);
            const label = (
              (await c.getAttribute("aria-label")) ||
              (await c.evaluate((el) => el.closest("label,div")?.innerText || "")) ||
              ""
            ).toLowerCase();
            try {
              if (/18/.test(label) && !/1[0-7]/.test(label)) {
                if (!(await c.isChecked())) await c.check({ force: true });
                await rec(page, { op: "check", name: `18+:${label.slice(0, 30)}`, section: "target" });
              } else if (/[0-9]|enfant|child|ado|teen/.test(label)) {
                if (await c.isChecked()) await c.uncheck({ force: true });
                await rec(page, { op: "uncheck", name: label.slice(0, 30), section: "target" });
              }
            } catch {
              /* ignore */
            }
          }
          for (let i = 0; i < 10; i++) {
            const body = await page.locator("body").innerText();
            if (/enfant|children|appeal/i.test(body)) await clickOuiNon(page, false, { section: "target" });
            if (!(await nextBtn(page, { section: "target" })) && !(await saveBtn(page, { section: "target" })))
              break;
            await sleep(page, 1200);
            if (/app-content\/overview/.test(page.url())) break;
          }
        },
      },
      {
        match: /sécurité des données|data safety/i,
        section: "data-safety",
        fn: async (page) => {
          await clickName(page, [/Commencer|Start|Suivant|Next/i], { section: "data-safety" });
          await sleep(page, 1500);
          for (let i = 0; i < 25; i++) {
            await snap(page, `safety-${i}`);
            const body = await page.locator("body").innerText();
            if (/collecte|collect|partage|share/i.test(body)) await clickOuiNon(page, false, { section: "data-safety" });
            if (/aperçu|preview|récapitulatif|summary/i.test(body)) {
              await clickName(page, [/Soumettre|Submit|Enregistrer|Save/i], { section: "data-safety" });
              break;
            }
            if (!(await nextBtn(page, { section: "data-safety" }))) {
              await saveBtn(page, { section: "data-safety" });
              break;
            }
            await sleep(page, 1200);
          }
        },
      },
      {
        match: /identifiant publicitaire|advertising id/i,
        section: "ad-id",
        fn: async (page) => {
          await clickOuiNon(page, false, { section: "ad-id" });
          await saveBtn(page, { section: "ad-id" });
        },
      },
      {
        match: /gouvernement|government/i,
        section: "government",
        fn: async (page) => {
          await clickOuiNon(page, false, { section: "government" });
          await saveBtn(page, { section: "government" });
        },
      },
      {
        match: /financi/i,
        section: "financial",
        fn: async (page) => {
          await clickOuiNon(page, false, { section: "financial" });
          await saveBtn(page, { section: "financial" });
        },
      },
      {
        match: /santé|health/i,
        section: "health",
        fn: async (page) => {
          await clickOuiNon(page, false, { section: "health" });
          await saveBtn(page, { section: "health" });
        },
      },
      {
        match: /actualité|news/i,
        section: "news",
        fn: async (page) => {
          await clickOuiNon(page, false, { section: "news" });
          await saveBtn(page, { section: "news" });
        },
      },
      {
        match: /covid/i,
        section: "covid",
        fn: async (page) => {
          await clickOuiNon(page, false, { section: "covid" });
          await saveBtn(page, { section: "covid" });
        },
      },
      {
        match: /commerçant|trader/i,
        section: "trader",
        fn: async (page) => {
          await clickOuiNon(page, true, { section: "trader" });
          await saveBtn(page, { section: "trader" });
        },
      },
      {
        match: /annonce|^ads$/i,
        section: "ads",
        fn: async (page) => {
          await clickOuiNon(page, false, { section: "ads" });
          await saveBtn(page, { section: "ads" });
        },
      },
      {
        match: /connexion|app access|testing/i,
        section: "app-access",
        fn: async (page) => {
          await clickOuiNon(page, false, { section: "app-access" });
          await saveBtn(page, { section: "app-access" });
        },
      },
    ];

    // Also try common deep links not yet discovered
    const extra = {
      "Classification du contenu": `${base}/app-content/content-rating`,
      "Sécurité des données": `${base}/app-content/data-safety`,
      "Identifiant publicitaire": `${base}/app-content/advertising-id`,
      "Applis gouvernementales": `${base}/app-content/government-apps`,
      "Fonctionnalités financières": `${base}/app-content/financial-features`,
      Santé: `${base}/app-content/health`,
      "Cible et contenu": `${base}/app-content/target-audience-content`,
    };
    for (const [k, v] of Object.entries(extra)) {
      if (!Object.values(discovered).includes(v)) discovered[k] = v;
    }

    const done = new Set();
    for (const [hint, url] of Object.entries(discovered)) {
      const handler = handlers.find((h) => h.match.test(hint) || h.match.test(url));
      if (!handler) {
        console.log(`No handler for ${hint}`);
        continue;
      }
      if (done.has(handler.section)) continue;
      done.add(handler.section);
      await run(page, handler.section, url, handler.fn);
    }

    // Final overview
    await page.goto(`${base}/app-content/overview`, { waitUntil: "domcontentloaded" });
    await sleep(page, 3000);
    const final = await snap(page, "overview-final2");
    const left = (final.text.match(/Attention requise \((\d+)\)/) || [])[1];
    flow.result = { attentionRemaining: left || null };
    // Deduplicate steps lightly by keeping all (recording fidelity)
    // Build canonical deep-link replay recipe
    flow.replayRecipe = Object.entries(discovered).map(([hint, url]) => ({ hint, url }));
    save();
    fs.copyFileSync(flowPath, path.join(RECORDINGS_DIR, `${slug}.declarations.flow.json`));
    console.log(`\nAttention remaining: ${left}`);
    console.log(`Flow: ${flowPath} (${flow.steps.length} steps)`);
    console.log(final.text.slice(0, 1000));
  } finally {
    await browser.close().catch(() => {});
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
