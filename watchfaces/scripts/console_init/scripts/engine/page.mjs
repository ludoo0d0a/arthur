/**
 * Generic Playwright page engine: select / click / fill / check / read / goto.
 * No Play Console product knowledge — step JSON carries labels, xpath, match hints.
 */
import { extractAppIdFromUrl } from "./url.mjs";

function escapeRe(s) {
  return String(s).replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

function nameCandidates(step) {
  return [step.name, ...(step.alts || [])].filter(Boolean).map(String);
}

/** Strip leading "radio " used in recorded names. */
function roleName(raw) {
  return String(raw).replace(/^radio\s+/i, "");
}

/** Support "/pattern/flags" from recorded flows, else literal (exact or soft). */
function nameRe(raw, { exact = false } = {}) {
  const s = String(raw);
  const m = s.match(/^\/(.+)\/([gimsuy]*)$/);
  if (m) return new RegExp(m[1], m[2] || "i");
  const esc = escapeRe(s);
  return exact ? new RegExp(`^${esc}$`, "i") : new RegExp(esc, "i");
}

export class PageEngine {
  /**
   * @param {import('playwright').Page} page
   * @param {import('playwright').BrowserContext} context
   */
  constructor(page, context) {
    this.page = page;
    this.context = context;
  }

  url() {
    return this.page.url();
  }

  async goto(url, { waitMs = 1500 } = {}) {
    await this.page.goto(url, { waitUntil: "domcontentloaded" });
    if (waitMs) await this.page.waitForTimeout(waitMs);
  }

  async wait(ms) {
    await this.page.waitForTimeout(ms);
  }

  async waitForUrl(pattern, { timeoutMs = 30000 } = {}) {
    const re = pattern instanceof RegExp ? pattern : new RegExp(pattern);
    await this.page.waitForURL(re, { timeout: timeoutMs });
  }

  /**
   * Resolve a locator from step data. Strategies (in order unless prefer=xpath):
   * role radio/button/link/checkbox, text, then xpath.
   */
  async resolveLocator(step, { op = "click" } = {}) {
    const preferXpath = step.prefer === "xpath" || step.strategy === "xpath";
    const matchLast = step.match === "last";
    const xpath = step.xpath;

    if (preferXpath && xpath) {
      const loc = this.page.locator(`xpath=${xpath}`);
      if (await loc.first().isVisible().catch(() => false)) return loc.first();
    }

    const names = nameCandidates(step);
    for (const n of names) {
      const raw = roleName(n);
      const exactRe = nameRe(raw, { exact: true });
      const softRe = nameRe(raw, { exact: false });
      const roles = step.roles || ["radio", "button", "link", "checkbox", "text"];
      const locs = [];
      for (const role of roles) {
        if (role === "radio") locs.push(this.page.getByRole("radio", { name: exactRe }));
        else if (role === "button") locs.push(this.page.getByRole("button", { name: softRe }));
        else if (role === "link") locs.push(this.page.getByRole("link", { name: softRe }));
        else if (role === "checkbox") locs.push(this.page.getByRole("checkbox", { name: softRe }));
        else if (role === "text") locs.push(this.page.getByText(softRe));
      }
      for (const loc of locs) {
        const count = await loc.count().catch(() => 0);
        if (count === 0) continue;
        const target = matchLast && count > 1 ? loc.nth(count - 1) : loc.first();
        if (await target.isVisible().catch(() => false)) return target;
      }
    }

    if (xpath) {
      const loc = this.page.locator(`xpath=${xpath}`);
      if (await loc.first().isVisible().catch(() => false)) return loc.first();
      // xpath drifted + match last Create-like buttons
      if (matchLast && op === "click") {
        const soft = nameCandidates(step).map(roleName).filter(Boolean);
        if (soft.length) {
          const re = new RegExp(soft.map(escapeRe).join("|"), "i");
          const buttons = this.page.getByRole("button", { name: re });
          const n = await buttons.count().catch(() => 0);
          if (n > 0) return buttons.nth(n - 1);
        }
      }
    }
    return null;
  }

  async click(step) {
    const loc = await this.resolveLocator(step, { op: "click" });
    if (!loc) return false;
    // Play Console modals/overlays often intercept normal clicks.
    await loc.click({ force: true }).catch(() => loc.click({ timeout: 8000 }));
    return true;
  }

  async check(step) {
    const loc = await this.resolveLocator(step, { op: "check" });
    if (!loc) return false;
    await loc.check({ force: true }).catch(() => loc.click());
    return true;
  }

  async uncheck(step) {
    if (step.xpath) {
      const loc = this.page.locator(`xpath=${step.xpath}`);
      if (await loc.first().isVisible().catch(() => false)) {
        await loc.first().uncheck({ force: true }).catch(() => loc.first().click());
        return true;
      }
    }
    const loc = await this.resolveLocator(step, { op: "uncheck" });
    if (!loc) return false;
    await loc.uncheck({ force: true }).catch(() => loc.click());
    return true;
  }

  async fill(step, value) {
    const labels = nameCandidates(step);
    for (const label of labels) {
      const re = new RegExp(escapeRe(label), "i");
      const loc = this.page.getByLabel(re).or(this.page.getByRole("textbox", { name: re }));
      if (await loc.first().isVisible().catch(() => false)) {
        await loc.first().fill(String(value));
        return true;
      }
    }
    if (step.xpath) {
      const loc = this.page.locator(`xpath=${step.xpath}`);
      if (await loc.first().isVisible().catch(() => false)) {
        await loc.first().fill(String(value));
        return true;
      }
    }
    return false;
  }

  /** Read current URL app id; poll context pages; optional dashboard click. */
  async captureAppId({ timeoutMs = 20000, tryDashboard = true } = {}) {
    let appId = extractAppIdFromUrl(this.page.url());
    const deadline = Date.now() + timeoutMs;
    let i = 0;
    while (!appId && Date.now() < deadline) {
      await this.page.waitForTimeout(500);
      for (const p of this.context.pages()) {
        appId = extractAppIdFromUrl(p.url());
        if (appId) {
          this.page = p;
          break;
        }
      }
      if (!appId && tryDashboard && i === 10) {
        const dash = this.page.getByRole("link", { name: /dashboard|tableau de bord/i }).first();
        if (await dash.isVisible().catch(() => false)) {
          await dash.click().catch(() => {});
          await this.page.waitForTimeout(1500);
        }
      }
      i++;
    }
    if (!appId) {
      try {
        await this.waitForUrl(/\/app\/\d+(?:\/|$)/, { timeoutMs: 15000 });
        appId = extractAppIdFromUrl(this.page.url());
      } catch {
        /* missing */
      }
    }
    return appId;
  }

  readText() {
    return this.page.evaluate(() => document.body?.innerText || "");
  }
}
