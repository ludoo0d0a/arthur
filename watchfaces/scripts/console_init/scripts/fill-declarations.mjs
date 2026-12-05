#!/usr/bin/env node
/**
 * Fill + record Play Console App content declarations (CDP).
 * Writes flows/<slug>.declarations.flow.json for later replay.
 *
 *   node scripts/fill-declarations.mjs --slug <slug>
 *   ./record.sh --slug <slug> --declarations
 * Replay: ./replay.sh --slug <slug> --declarations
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
const replayOnly = Boolean(args.replay);
const cfg = loadConfig(slug);
const appId = cfg.playConsole?.appId;
if (!appId) throw new Error("Missing playConsole.appId");
const dev = cfg.developerId || DEVELOPER_ID;
const base = `https://play.google.com/console/u/0/developers/${dev}/app/${appId}`;
const overview = `${base}/app-content/overview`;
const privacyUrl = cfg.contact?.privacyPolicyUrl || "https://arthur.geoking.fr/privacy.html";
const email = cfg.declarations?.contentRating?.iarcEmail || cfg.contact?.email;

const flowPath = path.join(INIT_ROOT, "flows", `${slug}.declarations.flow.json`);
const flow = {
  slug: "{{slug}}",
  appId: "{{appId}}",
  kind: "declarations",
  recordedAt: new Date().toISOString(),
  overview: overview.replace(`/app/${appId}/`, "/app/{{appId}}/"),
  answers: {
    privacyPolicyUrl: privacyUrl,
    containsAds: false,
    advertisingId: false,
    governmentApp: false,
    financialFeatures: false,
    healthApp: false,
    newsApp: false,
    dataSafetyCollects: false,
    targetAge: "all",
    targetAges: ["5-", "6-8", "9-12", "13-15", "16-17", "18+"],
    teacherApproved: false,
    trader: true,
    appAccessAllAvailable: true,
    iarcEmail: email,
  },
  steps: [],
};

async function xpathFor(handle) {
  if (!handle) return null;
  return handle.evaluate((node) => {
    if (node.id) return `//*[@id="${CSS.escape(node.id)}"]`;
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

function placeholderizeUrl(url) {
  return String(url || "").replace(/\/app\/\d+(?=\/|$)/, "/app/{{appId}}");
}

async function rec(page, step) {
  const entry = {
    at: new Date().toISOString(),
    url: placeholderizeUrl(page.url()),
    ...step,
  };
  if (typeof entry.value === "string") entry.value = placeholderizeUrl(entry.value);
  if (typeof entry.url === "string") entry.url = placeholderizeUrl(entry.url);
  flow.steps.push(entry);
  console.log(`● ${step.op} ${step.name || step.section || ""} ${step.value ?? ""}`);
  // Persist incrementally so a crash still leaves a usable recording
  fs.mkdirSync(path.dirname(flowPath), { recursive: true });
  fs.writeFileSync(flowPath, JSON.stringify(flow, null, 2) + "\n");
}

async function sleep(page, ms = 1500) {
  await page.waitForTimeout(ms);
}

async function snap(page, label) {
  const info = await page.evaluate(() => ({
    href: location.href,
    text: document.body.innerText.slice(0, 4000),
    buttons: [...document.querySelectorAll("button, a")]
      .map((b) => (b.innerText || "").trim().replace(/\s+/g, " ").slice(0, 90))
      .filter((t) => t && t.length < 90)
      .slice(0, 50),
  }));
  fs.mkdirSync(RECORDINGS_DIR, { recursive: true });
  fs.writeFileSync(path.join(RECORDINGS_DIR, `decl-${label}.json`), JSON.stringify(info, null, 2));
  return info;
}

async function clickRe(page, patterns, meta = {}) {
  const list = Array.isArray(patterns) ? patterns : [patterns];
  for (const p of list) {
    const re = typeof p === "string" ? new RegExp(p, "i") : p;
    // Prefer roles before getByText — free text often matches help copy
    // (e.g. "aucune connexion…") instead of the Non radio.
    for (const loc of [
      page.getByRole("radio", { name: re }),
      page.getByRole("checkbox", { name: re }),
      page.getByRole("button", { name: re }),
      page.getByRole("link", { name: re }),
      page.getByText(re, { exact: Boolean(re.source?.startsWith("^") && re.source?.endsWith("$")) }),
    ]) {
      try {
        const el = loc.first();
        if (await el.isVisible({ timeout: 1200 })) {
          const handle = await el.elementHandle();
          if (await el.evaluate((n) => n.getAttribute?.("role") === "radio" || n.type === "radio").catch(() => false)) {
            await el.check({ force: true }).catch(() => el.click({ timeout: 8000 }));
          } else {
            await el.click({ timeout: 8000 });
          }
          await rec(page, {
            op: "click",
            name: p instanceof RegExp ? `/${p.source}/${p.flags || "i"}` : String(p),
            xpath: await xpathFor(handle),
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

async function fillRe(page, labelPatterns, value, meta = {}) {
  const list = Array.isArray(labelPatterns) ? labelPatterns : [labelPatterns];
  for (const p of list) {
    const re = typeof p === "string" ? new RegExp(p, "i") : p;
    const loc = page.getByLabel(re).or(page.getByRole("textbox", { name: re }));
    try {
      if (await loc.first().isVisible({ timeout: 1500 })) {
        const handle = await loc.first().elementHandle();
        await loc.first().fill(String(value));
        await rec(page, {
          op: "fill",
          name: String(p),
          value: String(value),
          xpath: await xpathFor(handle),
          ...meta,
        });
        return true;
      }
    } catch {
      /* next */
    }
  }
  return false;
}

async function chooseNo(page, meta = {}) {
  if (
    await clickRe(
      page,
      [
        /^Non$/i,
        /^No$/i,
        /ne contient pas/i,
        /does not contain/i,
        /n['’ ]utilise pas/i,
        /does not use/i,
        /Mon appli ne/i,
        /My app does not/i,
        /Aucune/i,
        /No,? this/i,
        /No,? my/i,
      ],
      { ...meta, answer: "no" },
    )
  ) {
    return true;
  }
  const radios = page.getByRole("radio");
  const n = await radios.count();
  if (n >= 2) {
    const r = radios.nth(1);
    const handle = await r.elementHandle();
    await r.check({ force: true }).catch(() => r.click());
    await rec(page, { op: "click", name: "radio[1]=No", xpath: await xpathFor(handle), ...meta });
    return true;
  }
  return false;
}

async function chooseYes(page, meta = {}) {
  if (await clickRe(page, [/^Oui$/i, /^Yes$/i], { ...meta, answer: "yes" })) return true;
  const radios = page.getByRole("radio");
  if (await radios.count()) {
    const r = radios.first();
    const handle = await r.elementHandle();
    await r.check({ force: true }).catch(() => r.click());
    await rec(page, { op: "click", name: "radio[0]=Yes", xpath: await xpathFor(handle), ...meta });
    return true;
  }
  return false;
}

async function saveNext(page, meta = {}) {
  for (let i = 0; i < 6; i++) {
    const clicked = await clickRe(
      page,
      [
        /^Enregistrer$/,
        /^Save$/,
        /^Soumettre$/,
        /^Submit$/,
        /^Suivant$/,
        /^Next$/,
        /^Continuer$/,
        /^Continue$/,
        /^Confirmer$/,
        /^Confirm$/,
        /^Terminer$/,
        /^Done$/,
      ],
      meta,
    );
    await sleep(page, 1800);
    if (!clicked) break;
    // stop if back on overview
    if (/app-content\/overview/.test(page.url())) break;
  }
}

async function gotoOverview(page) {
  await page.goto(overview, { waitUntil: "domcontentloaded", timeout: 60000 });
  await rec(page, { op: "goto", value: overview, name: "overview" });
  await sleep(page, 3000);
}

function classifyPage(text, url) {
  const t = text.toLowerCase();
  const u = url.toLowerCase();
  if (/privacy-policy|règles de confidentialité|privacy policy/.test(t + u)) return "privacy";
  if (/identifiant publicitaire|advertising id/.test(t + u)) return "ad-id";
  if (/\bannonces\b|\bads\b|contient des annonces|contains ads/.test(t + u) && !/identifiant/.test(t))
    return "ads";
  if (/sécurité des données|data safety|data security/.test(t + u)) return "data-safety";
  if (/classification du contenu|content rating|iarc|questionnaire/.test(t + u)) return "content-rating";
  if (/cible et contenu|target audience|tranche d.?âge|target age/.test(t + u)) return "target";
  if (/informations de connexion|app access|accès à l.?appli/.test(t + u)) return "app-access";
  if (/gouvernement|government/.test(t + u)) return "government";
  if (/financière|financial/.test(t + u)) return "financial";
  if (/santé|health/.test(t + u)) return "health";
  if (/actualité|news app/.test(t + u)) return "news";
  if (/covid/.test(t + u)) return "covid";
  if (/commerçant|trader|merchant/.test(t + u)) return "trader";
  return "unknown";
}

async function fillByKind(page, kind) {
  await snap(page, `${kind}-open`);
  await rec(page, { op: "section", name: kind, value: page.url() });

  switch (kind) {
    case "privacy": {
      const ok = await fillRe(page, [/confidentialité|privacy|URL/i], privacyUrl, { section: kind });
      if (!ok) {
        const box = page.locator("input[type=url], input[type=text]").first();
        if (await box.isVisible().catch(() => false)) {
          const handle = await box.elementHandle();
          await box.fill(privacyUrl);
          await rec(page, {
            op: "fill",
            name: "privacy-url",
            value: privacyUrl,
            xpath: await xpathFor(handle),
            section: kind,
          });
        }
      }
      await saveNext(page, { section: kind });
      break;
    }
    case "ads":
    case "ad-id":
    case "government":
    case "financial":
    case "health":
    case "news":
    case "covid":
      await chooseNo(page, { section: kind });
      await saveNext(page, { section: kind });
      break;
    case "trader":
      await chooseYes(page, { section: kind });
      await saveNext(page, { section: kind });
      break;
    case "app-access": {
      // "Une partie de votre appli est-elle limitée ?" → Non
      // Do NOT match help text like "aucune connexion…" (that caused infinite overview loops).
      const non = page.getByRole("radio", { name: /^(Non|No)$/i });
      if (await non.first().isVisible().catch(() => false)) {
        await non.first().check({ force: true }).catch(() => non.first().click());
        await rec(page, {
          op: "click",
          name: "/^Non$/i",
          roles: ["radio"],
          alts: ["No"],
          section: kind,
        });
      } else {
        await clickRe(page, [/^Non$/i, /^No$/i], { section: kind });
      }
      await saveNext(page, { section: kind });
      break;
    }
    case "target": {
      // All age bands including minors (watch faces are for everyone)
      const ageBands = page.locator("[debug-id=age-band-checkboxes]");
      const ageCount = await ageBands.count();
      for (let i = 0; i < ageCount; i++) {
        const el = ageBands.nth(i);
        const input = el.locator("input");
        const checked = await input.isChecked().catch(async () => (await el.getAttribute("aria-checked")) === "true");
        if (!checked) {
          await el.click({ force: true });
          await rec(page, { op: "check", name: `age-band:${(await el.innerText()).trim().slice(0, 40)}`, section: kind });
          await sleep(page, 300);
        }
      }
      // Dismiss under-13 warning modal
      const okModal = page.getByRole("button", { name: /^OK$/i });
      if (await okModal.first().isVisible().catch(() => false)) {
        await okModal.first().click({ force: true });
        await rec(page, { op: "click", name: "modal OK under-13", section: kind });
        await sleep(page, 600);
      }
      // Do not enable adults-only limiter
      const adultsOnly = page.locator("[debug-id=adults-only-checkbox] input");
      if (await adultsOnly.count()) {
        if (await adultsOnly.isChecked().catch(() => false)) {
          await page.locator("[debug-id=adults-only-checkbox]").click({ force: true });
          await rec(page, { op: "uncheck", name: "adults-only", section: kind });
        }
      }
      await saveNext(page, { section: kind });
      // multi-step: COPPA cert, ads confirm, Teacher Approved = No, summary save
      for (let i = 0; i < 12; i++) {
        if (/app-content\/overview/.test(page.url())) break;
        const body = await page.locator("body").innerText();
        const legal = page.locator("[debug-id=legal-compliance-accepted-checkbox]");
        if (await legal.count()) {
          await legal.locator("input").check({ force: true }).catch(async () => legal.click({ force: true }));
          await rec(page, { op: "check", name: "legal-compliance-accepted-checkbox", section: kind });
        }
        if (/Approuvé par les enseignants|Teacher.?Approved/i.test(body)) {
          await clickRe(page, [/Ne pas inclure mon appli/i, /Not include/i], { section: kind });
        }
        if (/enfant|children|appeal|store presence|conçue pour/i.test(body)) {
          await chooseNo(page, { section: kind });
          await clickRe(page, [/N['']est pas conçue pour les enfants/i, /Not designed for children/i, /Public mixte/i], {
            section: kind,
          });
        }
        const saveBtn = page.getByRole("button", { name: /^Enregistrer$|^Save$/i });
        if (/Résumé|Summary|Voici ce que vous nous avez indiqué/i.test(body) && (await saveBtn.first().isVisible().catch(() => false))) {
          if (!(await saveBtn.first().isDisabled().catch(() => true))) {
            await saveBtn.first().click({ force: true });
            await rec(page, { op: "click", name: "Enregistrer target", section: kind });
            await sleep(page, 2500);
            break;
          }
        }
        if (!(await clickRe(page, [/^Suivant$/, /^Next$/, /^Enregistrer$/, /^Save$/], { section: kind }))) break;
        await sleep(page, 1500);
        if (await okModal.first().isVisible().catch(() => false)) {
          await okModal.first().click({ force: true });
          await sleep(page, 500);
        }
      }
      break;
    }
    case "data-safety": {
      await clickRe(page, [/Commencer|Start|Suivant|Next/i], { section: kind });
      await sleep(page, 1500);
      for (let i = 0; i < 20; i++) {
        if (/app-content\/overview/.test(page.url())) break;
        await snap(page, `data-safety-${i}`);
        const body = await page.locator("body").innerText();
        if (/collecte|collect|partage|share|données utilisateur|user data/i.test(body)) {
          await chooseNo(page, { section: kind });
        }
        if (/aperçu|preview|récapitulatif|summary/i.test(body)) {
          await clickRe(page, [/Soumettre|Submit|Enregistrer|Save/i], { section: kind });
          await sleep(page, 2000);
          break;
        }
        if (!(await clickRe(page, [/^Suivant$/, /^Next$/, /Continuer|Continue/i], { section: kind }))) {
          await saveNext(page, { section: kind });
          break;
        }
        await sleep(page, 1500);
      }
      break;
    }
    case "content-rating": {
      await fillRe(page, [/e-?mail|courriel/i], email, { section: kind });
      await clickRe(page, [/Commencer|Start|Continuer|Continue|Suivant|Next/i], { section: kind });
      await sleep(page, 2000);
      await clickRe(
        page,
        [/tous les autres/i, /all other/i, /^Other$/i, /Personnalisation/i, /Personalization/i],
        { section: kind },
      );
      for (let i = 0; i < 30; i++) {
        if (/app-content\/overview/.test(page.url())) break;
        await snap(page, `rating-${i}`);
        const body = await page.locator("body").innerText();
        if (/ESRB|PEGI|classification attribuée|rating assigned|résultat/i.test(body)) {
          await clickRe(page, [/Enregistrer|Save|Confirmer|Confirm|Terminer|Done|Soumettre|Submit/i], {
            section: kind,
          });
          await sleep(page, 2000);
          break;
        }
        if (/violence|sexe|sexual|drogue|drug|arme|weapon|terrori|user.generated|généré par|achat in.?app|purchase|localisation|location/i.test(body)) {
          await chooseNo(page, { section: kind });
        }
        if (!(await clickRe(page, [/^Suivant$/, /^Next$/, /Continuer|Continue/i], { section: kind }))) {
          await saveNext(page, { section: kind });
          break;
        }
        await sleep(page, 1200);
      }
      break;
    }
    default: {
      // Unknown: prefer No then save
      await chooseNo(page, { section: kind });
      await saveNext(page, { section: kind });
    }
  }
}

async function startButtons(page) {
  return page.getByRole("button", { name: /Commencer la déclaration|Start declaration/i });
}

async function main() {
  if (replayOnly && fs.existsSync(flowPath)) {
    console.log(`Replay with: ./replay.sh --slug ${slug} --declarations`);
  }

  const { browser, context, page: p0 } = await connectConsoleBrowser(chromium);
  let page = context.pages().find((p) => /play\.google\.com\/console/.test(p.url())) || p0;
  await page.bringToFront();
  page.setDefaultTimeout(30000);

  try {
    // Direct privacy first (known deep link)
    console.log("\n=== privacy (deep link) ===");
    const privacyDeep = `${base}/app-content/privacy-policy`;
    await page.goto(privacyDeep, { waitUntil: "domcontentloaded" });
    await rec(page, { op: "goto", value: privacyDeep, name: "privacy" });
    await sleep(page, 2500);
    if (/privacy-policy/.test(page.url())) {
      await fillByKind(page, "privacy");
    }

    // Target audience deep link
    console.log("\n=== target (deep link) ===");
    const targetDeep = `${base}/app-content/target-audience-content`;
    await page.goto(targetDeep, { waitUntil: "domcontentloaded" });
    await rec(page, { op: "goto", value: targetDeep, name: "target" });
    await sleep(page, 2500);
    if (/target-audience/.test(page.url())) {
      await fillByKind(page, "target");
    }

    // Walk remaining via overview start buttons
    for (let round = 0; round < 12; round++) {
      await gotoOverview(page);
      const finalSnap = await snap(page, `overview-round-${round}`);
      const attention = (finalSnap.text.match(/Attention requise \((\d+)\)/) || [])[1];
      console.log(`\n--- overview round ${round}: attention=${attention || "?"} ---`);
      if (attention === "0") {
        console.log("All declarations cleared.");
        break;
      }

      const btns = await startButtons(page);
      const count = await btns.count();
      console.log(`Start buttons visible: ${count}`);
      if (count < 1) {
        // try Manage links
        const manage = page.getByRole("button", { name: /Gérer|Manage|Modifier|Edit/i });
        if (await manage.count()) {
          await manage.first().click();
          await rec(page, { op: "click", name: "Gérer/Manage first" });
          await sleep(page, 2500);
        } else {
          console.log("No more start/manage buttons.");
          break;
        }
      } else {
        // Always click the first remaining "Commencer" (list shrinks as we complete)
        const btn = btns.first();
        const handle = await btn.elementHandle();
        // Try to capture section title near button
        const title = await btn.evaluate((el) => {
          let root = el;
          for (let i = 0; i < 8 && root; i++) {
            const txt = (root.innerText || "").split("\n").map((s) => s.trim()).filter(Boolean);
            const cand = txt.find(
              (t) =>
                t.length > 3 &&
                t.length < 60 &&
                !/Commencer|Start|Conséquences|En savoir|Attention|Traitée/i.test(t),
            );
            if (cand) return cand;
            root = root.parentElement;
          }
          return "";
        });
        await btn.click();
        await rec(page, {
          op: "click",
          name: "Commencer la déclaration",
          sectionHint: title,
          xpath: await xpathFor(handle),
        });
        await sleep(page, 3000);
      }

      const body = await page.locator("body").innerText();
      const kind = classifyPage(body, page.url());
      console.log(`Opened section kind=${kind} url=${page.url()} hint`);
      await fillByKind(page, kind);
      await sleep(page, 1500);
    }

    await gotoOverview(page);
    const done = await snap(page, "overview-final");
    const left = (done.text.match(/Attention requise \((\d+)\)/) || [])[1];
    flow.result = { attentionRemaining: left || null, url: done.href };
    fs.writeFileSync(flowPath, JSON.stringify(flow, null, 2) + "\n");
    // also copy under recordings for local debug
    fs.copyFileSync(flowPath, path.join(RECORDINGS_DIR, `${slug}.declarations.flow.json`));

    console.log("\n==========");
    console.log(`Attention remaining: ${left ?? "unknown"}`);
    console.log(`Flow saved: ${flowPath} (${flow.steps.length} steps)`);
    console.log(done.text.slice(0, 1200));
  } finally {
    await browser.close().catch(() => {});
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
