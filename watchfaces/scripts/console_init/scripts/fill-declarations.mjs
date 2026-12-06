#!/usr/bin/env node
/**
 * Fill + record Play Console App content declarations (CDP).
 * Writes flows/<slug>.declarations.flow.json for later replay.
 *
 *   node scripts/fill-declarations.mjs --slug <slug>
 *   ./record.sh --slug <slug> --declarations
 * Pending only (replay): ./replay.sh --slug <slug> --from declarations
 *   node scripts/fill-declarations.mjs --slug <slug> --pending-only
 */
import { chromium } from "playwright";
import fs from "node:fs";
import path from "node:path";
import { pathToFileURL } from "node:url";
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
const slug = args.slug || args._?.[0] || null;
const pendingOnly = Boolean(args["pending-only"] || args.pending);
const replayOnly = Boolean(args.replay);
/** Set when running as CLI or via runPendingDeclarations(). */
let cfg = null;
let appId = null;
let dev = null;
let base = null;
let overview = null;
let privacyUrl = null;
let email = null;

function bindConfig(config) {
  cfg = config;
  appId = cfg.playConsole?.appId;
  if (!appId || !/^\d{6,}$/.test(String(appId))) {
    throw new Error("Missing playConsole.appId");
  }
  dev = cfg.developerId || DEVELOPER_ID;
  base = `https://play.google.com/console/u/0/developers/${dev}/app/${appId}`;
  overview = `${base}/app-content/overview`;
  privacyUrl = cfg.contact?.privacyPolicyUrl || "https://arthur.geoking.fr/privacy.html";
  email = cfg.declarations?.contentRating?.iarcEmail || cfg.contact?.email;
}

const flow = {
  slug: "{{slug}}",
  appId: "{{appId}}",
  kind: "declarations",
  recordedAt: new Date().toISOString(),
  overview: "",
  answers: {
    privacyPolicyUrl: "",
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
    iarcEmail: "",
  },
  steps: [],
};

function flowPathFor(s) {
  return path.join(INIT_ROOT, "flows", `${s}.declarations.flow.json`);
}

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
  const s = slug || cfg?.slug;
  if (s) {
    const fp = flowPathFor(s);
    fs.mkdirSync(path.dirname(fp), { recursive: true });
    fs.writeFileSync(fp, JSON.stringify(flow, null, 2) + "\n");
  }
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
    // Never advance while an OK confirmation dialog is open (e.g. under-13 ages).
    if (/^(Suivant|Next|Enregistrer|Save|Soumettre|Submit|Continuer|Continue)$/i.test(re.source?.replace(/^\^|\$$/g, "") || "")) {
      await dismissOkDialog(page, meta, { waitMs: 1200 });
    }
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
          if (await el.isDisabled().catch(() => false)) continue;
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

/** Dismiss Play Console confirmation dialogs (under-13 ages, etc.). Prefer dialog-scoped OK. */
async function dismissOkDialog(page, meta = {}, { waitMs = 2500 } = {}) {
  const deadline = Date.now() + waitMs;
  let clicked = false;
  while (Date.now() <= deadline) {
    // Broad match: Play uses role=dialog; text may use NBSP around ages.
    const dialog = page.locator("[role=dialog]").filter({ hasText: /OK/i }).last();
    const okCandidates = [
      dialog.getByRole("button", { name: /^OK$/i }),
      page.getByRole("dialog").getByRole("button", { name: /^OK$/i }),
      page.locator("[role=dialog] button").filter({ hasText: /^OK$/i }),
      page.getByRole("button", { name: /^OK$/i }),
    ];
    let target = null;
    for (const loc of okCandidates) {
      const el = loc.first();
      if (await el.isVisible().catch(() => false)) {
        target = el;
        break;
      }
    }
    if (!target) {
      if (clicked) break;
      await sleep(page, 250);
      continue;
    }
    try {
      await target.click({ force: true, timeout: 5000 });
    } catch {
      await target.evaluate((n) => n.click()).catch(() => {});
    }
    await rec(page, { op: "click", name: "modal OK", ...meta });
    clicked = true;
    await sleep(page, 600);
    const still = await page
      .locator("[role=dialog]")
      .filter({ hasText: /OK/i })
      .last()
      .isVisible()
      .catch(() => false);
    if (!still) break;
  }
  return clicked;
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

/** Map overview / page titles (FR+EN) → fill kind. Prefer this over body heuristics. */
function classifyByTitle(title) {
  const t = String(title || "").toLowerCase().trim();
  if (!t) return null;
  if (/règles de confidentialité|privacy policy/.test(t)) return "privacy";
  if (/cible et contenu|target audience|target and content/.test(t)) return "target";
  if (/sécurité des données|data safety|data security/.test(t)) return "data-safety";
  if (/classification du contenu|content rating/.test(t)) return "content-rating";
  if (/identifiant publicitaire|advertising id/.test(t)) return "ad-id";
  if (/^annonces$|^ads$|contient des annonces|contains ads/.test(t)) return "ads";
  if (/informations de connexion|app access|accès à l.?appli/.test(t)) return "app-access";
  if (/gouvernement|government/.test(t)) return "government";
  if (/fonctionnalité.?financi|financial feature/.test(t)) return "financial";
  if (/santé|health/.test(t)) return "health";
  if (/actualité|news/.test(t)) return "news";
  if (/covid/.test(t)) return "covid";
  if (/commerçant|trader|merchant|professionnel|trader status/.test(t)) return "trader";
  return null;
}

function classifyPage(text, url, titleHint = "") {
  // 1) Explicit overview card / document title
  const byTitle = classifyByTitle(titleHint);
  if (byTitle) return byTitle;

  const t = text.toLowerCase();
  const u = url.toLowerCase();

  // 2) URL path (stepper labels pollute body text)
  if (/\/privacy-policy\b/.test(u)) return "privacy";
  if (/\/target-audience/.test(u)) return "target";
  if (/\/data-privacy-security|\/data-safety|\/data-security/.test(u)) return "data-safety";
  if (/\/ads\b|\/ads-declaration|\/advertising-id/.test(u)) {
    return /advertising-id|identifiant/.test(u + t) ? "ad-id" : "ads";
  }
  if (/\/content-rating/.test(u)) return "content-rating";
  if (/\/testing-credentials|\/app-access/.test(u)) return "app-access";
  if (/\/government/.test(u)) return "government";
  if (/\/financial/.test(u)) return "financial";
  if (/\/health/.test(u)) return "health";
  if (/\/news/.test(u)) return "news";
  if (/\/covid/.test(u)) return "covid";
  if (/\/trader|\/merchant/.test(u)) return "trader";

  // 3) Page document title embedded in body / browser title line
  const docTitle = classifyByTitle((text.split("\n").find((l) => l.trim()) || "").trim());
  if (docTitle) return docTitle;

  if (/privacy-policy|règles de confidentialité|privacy policy/.test(t + u)) return "privacy";
  if (/identifiant publicitaire|advertising id/.test(t + u)) return "ad-id";
  // Target before ads: body often includes stepper « Annonces » on âge-cible pages.
  if (/cible et contenu|target audience|tranche d.?âge|target age|âge cible/.test(t + u)) return "target";
  if (/contient des annonces|contains ads|votre appli contient.?elle des annonces/.test(t)) return "ads";
  if (/sécurité des données|data safety|data security/.test(t + u)) return "data-safety";
  if (/classification du contenu|content rating|iarc|questionnaire/.test(t + u)) return "content-rating";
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
      // All age bands including minors (watch faces are for everyone).
      // Suivant stays disabled until ≥1 band is checked — never skip this.
      const ageBands = page.locator("[debug-id=age-band-checkboxes]");
      let ageCount = await ageBands.count();
      if (ageCount === 0) {
        // Fallback: material checkboxes under the age form
        const byRole = page.getByRole("checkbox", {
          name: /5.?ans|6-8|9-12|13-15|16-17|18/i,
        });
        ageCount = await byRole.count();
        for (let i = 0; i < ageCount; i++) {
          const el = byRole.nth(i);
          const checked = await el.isChecked().catch(() => false);
          if (!checked) {
            await el.check({ force: true }).catch(() => el.click({ force: true }));
            await rec(page, {
              op: "check",
              name: `age-band:${(await el.innerText().catch(() => "")).trim().slice(0, 40) || i}`,
              section: kind,
            });
            await sleep(page, 250);
          }
        }
      } else {
        for (let i = 0; i < ageCount; i++) {
          const el = ageBands.nth(i);
          const input = el.locator("input");
          const checked = await input
            .isChecked()
            .catch(async () => (await el.getAttribute("aria-checked")) === "true");
          if (!checked) {
            await el.click({ force: true });
            await rec(page, {
              op: "check",
              name: `age-band:${(await el.innerText()).trim().slice(0, 40)}`,
              section: kind,
            });
            // Modal can appear as soon as a <13 band is selected
            await dismissOkDialog(page, { section: kind }, { waitMs: 1200 });
            await sleep(page, 200);
          }
        }
      }
      // Under-13 warning modal blocks Suivant until OK is clicked
      await dismissOkDialog(page, { section: kind }, { waitMs: 3500 });
      // Do not enable adults-only limiter
      const adultsOnly = page.locator("[debug-id=adults-only-checkbox] input");
      if (await adultsOnly.count()) {
        if (await adultsOnly.isChecked().catch(() => false)) {
          await page.locator("[debug-id=adults-only-checkbox]").click({ force: true });
          await rec(page, { op: "uncheck", name: "adults-only", section: kind });
        }
      }
      // Wait until Suivant is enabled (ages required); never re-click ages if dialog open
      const nextBtn = page.getByRole("button", { name: /^Suivant$|^Next$/i }).first();
      for (let w = 0; w < 10; w++) {
        await dismissOkDialog(page, { section: kind }, { waitMs: 400 });
        if (await nextBtn.isVisible().catch(() => false) && !(await nextBtn.isDisabled().catch(() => true))) break;
        const dialogOpen = await page.getByRole("dialog").first().isVisible().catch(() => false);
        if (dialogOpen) continue;
        // re-check any still-unchecked band
        const again = page.locator("[debug-id=age-band-checkboxes]");
        for (let i = 0; i < (await again.count()); i++) {
          const el = again.nth(i);
          const input = el.locator("input");
          const checked = await input
            .isChecked()
            .catch(async () => (await el.getAttribute("aria-checked")) === "true");
          if (!checked) await el.click({ force: true });
        }
        await dismissOkDialog(page, { section: kind }, { waitMs: 1500 });
        await sleep(page, 400);
      }
      await dismissOkDialog(page, { section: kind }, { waitMs: 500 });
      if (await nextBtn.isDisabled().catch(() => true)) {
        throw new Error("target ages: Suivant still disabled after checking age bands");
      }
      await saveNext(page, { section: kind });
      // multi-step: COPPA cert, ads confirm, Teacher Approved = No, summary save
      for (let i = 0; i < 12; i++) {
        if (/app-content\/overview/.test(page.url())) break;
        await dismissOkDialog(page, { section: kind }, { waitMs: 600 });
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
        await dismissOkDialog(page, { section: kind }, { waitMs: 800 });
      }
      break;
    }
    case "data-safety": {
      // 5 steps: Aperçu intro → Collecte (Oui/Non) → … → Aperçu final → Enregistrer
      // Do NOT match stepper « Aperçu » as the final summary (that caused infinite loops).
      for (let i = 0; i < 24; i++) {
        if (/app-content\/overview/.test(page.url())) break;
        await snap(page, `data-safety-${i}`);
        const body = await page.locator("body").innerText();
        const finalPreview =
          /Aperçu de la fiche Play\s*Store|Play Store preview|Aucune collecte de données déclarée|no data (collected|shared)/i.test(
            body,
          ) || /Étape\s*5\s*sur\s*5/i.test(body);

        if (finalPreview) {
          // Exact Enregistrer — never « Enregistrer le/comme brouillon »
          const save = page.getByRole("button", { name: /^Enregistrer$|^Save$/i });
          if (await save.first().isVisible().catch(() => false) && !(await save.first().isDisabled().catch(() => true))) {
            await save.first().click({ force: true });
            await rec(page, { op: "click", name: "Enregistrer data-safety", section: kind });
            await sleep(page, 2500);
            break;
          }
          if (await clickRe(page, [/^Soumettre$/, /^Submit$/], { section: kind })) {
            await sleep(page, 2500);
            break;
          }
        }

        // Collection / family-badge questions → Non (watch faces collect nothing)
        if (
          /collecte-t-elle|collects or shares|types de données utilisateur requis|règles pour les contenus familiaux|family policy/i.test(
            body,
          )
        ) {
          const nons = page.getByRole("radio", { name: /^(Non|No)$/i });
          const n = await nons.count();
          for (let r = 0; r < n; r++) {
            const el = nons.nth(r);
            if (!(await el.isVisible().catch(() => false))) continue;
            if (await el.isChecked().catch(() => false)) continue;
            await el.check({ force: true }).catch(() => el.click({ force: true }));
            await rec(page, { op: "click", name: `radio Non[${r}]`, section: kind });
            await sleep(page, 300);
          }
        }

        if (!(await clickRe(page, [/^Suivant$/, /^Next$/], { section: kind }))) {
          // Intro sometimes only has Suivant; avoid matching sidebar "Commencer"
          if (!(await clickRe(page, [/^Continuer$/, /^Continue$/], { section: kind }))) break;
        }
        await sleep(page, 1500);
      }
      break;
    }
    case "content-rating": {
      // Overview → IARC form:
      // - already applied (?applied=true / Terminée): DO NOTHING
      //   Never click « Répondre au nouveau questionnaire » (restarts the same form).
      // - incomplete: debug-id=edit-button « Modifier »
      // - fresh: « Répondre au questionnaire » only (not « nouveau »)
      const ratingBody = await page.locator("body").innerText();
      const alreadyApplied =
        /[?&]applied=true\b/i.test(page.url()) ||
        (/Classification actuelle/i.test(ratingBody) &&
          /Terminée|Completed|Questionnaire enregistré|Questionnaire saved/i.test(ratingBody));
      if (alreadyApplied) {
        console.log("content-rating already applied — skip (do not start new questionnaire)");
        await rec(page, {
          op: "section",
          name: "content-rating-already-applied",
          section: kind,
        });
        break;
      }

      if (
        /content-rating-overview/i.test(page.url()) ||
        /Répondre au questionnaire|Answer the questionnaire|Questionnaire incomplet/i.test(
          ratingBody,
        )
      ) {
        // Prefer resume incomplete questionnaire (edit-button), never "nouveau"
        const editQ = page.locator('button[debug-id="edit-button"]');
        const freshQ = page.getByRole("button", {
          name: /^Répondre au questionnaire$|^Answer the questionnaire$/i,
        });
        let clicked = false;
        for (const loc of [editQ, freshQ]) {
          const el = loc.first();
          if (!(await el.isVisible().catch(() => false))) continue;
          if (await el.isDisabled().catch(() => false)) continue;
          const handle = await el.elementHandle();
          await el.click();
          await rec(page, {
            op: "click",
            name: "/Répondre au questionnaire|Modifier questionnaire/i",
            xpath: await xpathFor(handle),
            section: kind,
          });
          clicked = true;
          break;
        }
        if (!clicked) {
          // Do NOT fall back to « Répondre au nouveau questionnaire »
          console.warn(
            "content-rating: no enabled start/edit control (refusing 'nouveau questionnaire')",
          );
          break;
        }
        await sleep(page, 2500);
      }

      // Category step: email + "Tous les autres types d'applications" + IARC ToS
      if (!(await fillRe(page, [/e-?mail|courriel|Adresse e-mail/i], email, { section: kind }))) {
        const emailBox = page.locator("input[type=email]").first();
        if (await emailBox.isVisible().catch(() => false)) {
          await emailBox.fill(String(email));
          await rec(page, { op: "fill", name: "email", value: String(email), section: kind });
        }
      }
      await clickRe(
        page,
        [
          /tous les autres types d['']applications/i,
          /all other app types/i,
          /tous les autres/i,
          /all other/i,
        ],
        { section: kind },
      );
      // Accept IARC terms if present
      const tos = page.getByRole("checkbox").filter({
        hasText: /Conditions d['']utilisation|IARC|terms/i,
      });
      if (await tos.first().isVisible().catch(() => false)) {
        await tos.first().check({ force: true }).catch(() => tos.first().click());
        await rec(page, { op: "check", name: "IARC terms", section: kind });
      } else {
        const anyCheck = page.locator("material-checkbox, [role=checkbox], input[type=checkbox]");
        const n = await anyCheck.count();
        for (let i = 0; i < n; i++) {
          const el = anyCheck.nth(i);
          const t = ((await el.innerText().catch(() => "")) +
            (await el.evaluate((e) => e.closest("label")?.innerText || "").catch(() => "")))
            .toLowerCase();
          if (/condition|iarc|terms/.test(t)) {
            await el.click({ force: true });
            await rec(page, { op: "check", name: "IARC terms", section: kind });
            break;
          }
        }
      }
      await clickRe(page, [/^Suivant$/i, /^Next$/i, /Continuer|Continue/i], { section: kind });
      await sleep(page, 2000);

      for (let i = 0; i < 35; i++) {
        const href = page.url();
        if (/\/app-content\/overview\/?(\?|$)/.test(href)) break;
        await snap(page, `rating-${i}`);
        const body = await page.locator("body").innerText();
        if (/ESRB|PEGI|classification attribuée|rating assigned|résultat|Récapitulatif/i.test(body)) {
          await clickRe(
            page,
            [/Enregistrer|Save|Confirmer|Confirm|Terminer|Done|Soumettre|Submit/i],
            { section: kind },
          );
          await sleep(page, 2000);
          break;
        }
        if (
          /violence|sexe|sexual|drogue|drug|arme|weapon|terrori|user.generated|généré par|achat in.?app|purchase|localisation|location|langage|language|humour|humor|peur|fear|thèmes|theme/i.test(
            body,
          )
        ) {
          await chooseNo(page, { section: kind });
        }
        if (
          !(await clickRe(page, [/^Suivant$/, /^Next$/, /Continuer|Continue/i], { section: kind }))
        ) {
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
  // Only "start declaration" — never Gérer/Manage (already treated).
  return page.getByRole("button", {
    name: /Commencer la déclaration|Start declaration/i,
  });
}

/**
 * Fill only declarations that still need attention (have "Commencer la déclaration").
 * Skips already-treated sections. Returns { attentionRemaining, filled, done }.
 */
export async function fillPendingDeclarations(page, { maxRounds = 16 } = {}) {
  if (!overview) throw new Error("bindConfig() required before fillPendingDeclarations");

  let filled = 0;
  for (let round = 0; round < maxRounds; round++) {
    await gotoOverview(page);
    const finalSnap = await snap(page, `overview-round-${round}`);
    const attention = (finalSnap.text.match(/Attention requise \((\d+)\)/) || [])[1];
    const btns = await startButtons(page);
    const count = await btns.count();
    console.log(
      `\n--- overview round ${round}: attention=${attention || "?"} commencer=${count} ---`,
    );

    if (attention === "0" || count < 1) {
      if (count < 1) {
        console.log("No « Commencer la déclaration » left — pending declarations done.");
      } else {
        console.log("All declarations cleared (Attention requise = 0).");
      }
      break;
    }

    const btn = btns.first();
    const handle = await btn.elementHandle();
    const title = await btn.evaluate((el) => {
      let root = el;
      for (let i = 0; i < 8 && root; i++) {
        const txt = (root.innerText || "")
          .split("\n")
          .map((s) => s.trim())
          .filter(Boolean);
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
    console.log(`→ Commencer: ${title || "(section)"}`);
    await btn.click();
    await rec(page, {
      op: "click",
      name: "Commencer la déclaration",
      sectionHint: title,
      xpath: await xpathFor(handle),
    });
    await sleep(page, 3000);

    const body = await page.locator("body").innerText();
    const pageTitle = await page.title().catch(() => "");
    // Identify by overview card title first (e.g. « Sécurité des données »), then doc title, URL, body.
    const kind =
      classifyByTitle(title) ||
      classifyByTitle(pageTitle.split("|")[0]) ||
      classifyPage(body, page.url(), title);
    console.log(`Opened section kind=${kind} title="${title || pageTitle}" url=${page.url()}`);
    await fillByKind(page, kind);
    filled++;
    await sleep(page, 1500);
  }

  await gotoOverview(page);
  const done = await snap(page, "overview-final");
  const left = (done.text.match(/Attention requise \((\d+)\)/) || [])[1];
  const startLeft = await startButtons(page);
  const commencerLeft = await startLeft.count();
  console.log(`\n==========`);
  console.log(`Filled this run: ${filled}`);
  console.log(`Attention remaining: ${left ?? "unknown"}`);
  console.log(`Commencer remaining: ${commencerLeft}`);
  return {
    attentionRemaining: left == null ? null : Number(left),
    commencerRemaining: commencerLeft,
    filled,
    done: commencerLeft === 0 || left === "0",
  };
}

/**
 * Run pending-only declarations against an existing CDP page (pipeline) or new session.
 */
export async function runPendingDeclarations({
  slug: slugArg,
  cfg: cfgArg,
  page = null,
  browser = null,
  keepOpen = false,
} = {}) {
  const s = slugArg || slug;
  if (!s) throw new Error("Missing slug");
  bindConfig(cfgArg || loadConfig(s));
  flow.slug = "{{slug}}";
  flow.appId = "{{appId}}";
  flow.overview = overview.replace(`/app/${appId}/`, "/app/{{appId}}/");
  flow.answers.privacyPolicyUrl = privacyUrl;
  flow.answers.iarcEmail = email;
  flow.steps = [];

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
    const result = await fillPendingDeclarations(p);
    flow.result = {
      attentionRemaining: result.attentionRemaining,
      commencerRemaining: result.commencerRemaining,
      filled: result.filled,
      done: result.done,
    };
    const outPath = path.join(INIT_ROOT, "flows", `${s}.declarations.flow.json`);
    fs.mkdirSync(path.dirname(outPath), { recursive: true });
    fs.writeFileSync(outPath, JSON.stringify(flow, null, 2) + "\n");
    fs.copyFileSync(outPath, path.join(RECORDINGS_DIR, `${s}.declarations.flow.json`));
    console.log(`Flow saved: ${outPath} (${flow.steps.length} steps)`);
    return { ...result, page: p, browser: b, cfg };
  } finally {
    if (owns && !keepOpen && b) await b.close().catch(() => {});
  }
}

async function main() {
  const s = requireSlug(args);
  bindConfig(loadConfig(s));

  if (replayOnly) {
    console.log(`Use: ./replay.sh --slug ${s} --from declarations`);
    console.log("(pending-only: only sections with « Commencer la déclaration »)");
  }

  if (pendingOnly) {
    const result = await runPendingDeclarations({ slug: s, keepOpen: false });
    if (!result.done) {
      console.warn("Some declarations still need attention.");
      process.exitCode = 2;
    }
    return;
  }

  const { browser, context, page: p0 } = await connectConsoleBrowser(chromium);
  let page = context.pages().find((p) => /play\.google\.com\/console/.test(p.url())) || p0;
  await page.bringToFront();
  page.setDefaultTimeout(30000);

  try {
    // Record mode: deep links first, then pending Commencer buttons only
    console.log("\n=== privacy (deep link) ===");
    const privacyDeep = `${base}/app-content/privacy-policy`;
    await page.goto(privacyDeep, { waitUntil: "domcontentloaded" });
    await rec(page, { op: "goto", value: privacyDeep, name: "privacy" });
    await sleep(page, 2500);
    if (/privacy-policy/.test(page.url())) {
      await fillByKind(page, "privacy");
    }

    console.log("\n=== target (deep link) ===");
    const targetDeep = `${base}/app-content/target-audience-content`;
    await page.goto(targetDeep, { waitUntil: "domcontentloaded" });
    await rec(page, { op: "goto", value: targetDeep, name: "target" });
    await sleep(page, 2500);
    if (/target-audience/.test(page.url())) {
      await fillByKind(page, "target");
    }

    await fillPendingDeclarations(page);

    const outPath = path.join(INIT_ROOT, "flows", `${s}.declarations.flow.json`);
    fs.writeFileSync(outPath, JSON.stringify(flow, null, 2) + "\n");
    fs.copyFileSync(outPath, path.join(RECORDINGS_DIR, `${s}.declarations.flow.json`));
    console.log(`Flow saved: ${outPath} (${flow.steps.length} steps)`);
  } finally {
    await browser.close().catch(() => {});
  }
}

const isMain =
  Boolean(process.argv[1]) &&
  import.meta.url === pathToFileURL(path.resolve(process.argv[1])).href;

if (isMain) {
  main().catch((e) => {
    console.error(e);
    process.exit(1);
  });
}
