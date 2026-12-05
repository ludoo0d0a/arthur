/**
 * Flow runner: executes JSON steps via PageEngine.
 * Vars/substitutions and side-effects (save appId) come from the caller context.
 */
import { PageEngine } from "./page.mjs";
import { findInPaginatedList } from "./list.mjs";

/**
 * @typedef {object} FlowContext
 * @property {(key: string) => string} getVar
 * @property {(s: any) => any} subst
 * @property {(appId: string) => void | Promise<void>} [onAppId]
 * @property {(msg: string) => void} [log]
 * @property {(msg: string) => void} [warn]
 */

export class FlowRunner {
  /**
   * @param {import('playwright').Page} page
   * @param {import('playwright').BrowserContext} context
   * @param {FlowContext} ctx
   */
  constructor(page, context, ctx) {
    this.engine = new PageEngine(page, context);
    this.ctx = ctx;
    this.log = ctx.log || console.log;
    this.warn = ctx.warn || console.warn;
  }

  get page() {
    return this.engine.page;
  }

  /**
   * Run steps. Supports find-existing-app with onFound: "skip-until-after:<op>".
   * @param {object[]} steps
   */
  async run(steps) {
    let i = 0;
    const list = [...steps];

    while (i < list.length) {
      const step = list[i];
      const op = step.op;
      const name = this.ctx.subst(step.name);
      const value = this.ctx.subst(step.value);
      const resolved = {
        ...step,
        name,
        value,
        alts: (step.alts || []).map((a) => this.ctx.subst(a)),
      };

      if (typeof value === "string" && value.includes("{{")) {
        throw new Error(`Unresolved placeholder in step value: ${value}`);
      }

      this.log(
        `→ ${op} ${name || ""} ${value != null && op !== "goto" ? value : ""}`.trimEnd(),
      );

      if (op === "section" || op === "discover") {
        // markers / badges from recorder — no UI action
        i++;
        continue;
      }

      if (op === "find-existing-app") {
        const pkg = this.ctx.getVar("package");
        const appName = this.ctx.getVar("appName");
        const slug = this.ctx.getVar("slug");
        // Search queries (short slug helps); hitTexts prefer unique package name.
        const queries = [
          ...new Set(
            [
              pkg,
              appName,
              slug,
              ...(step.queries || []).map((q) => this.ctx.subst(q)),
            ].filter(Boolean),
          ),
        ];
        const hitTexts = [pkg, appName].filter(Boolean);
        const home = step.listUrl
          ? this.ctx.subst(step.listUrl)
          : this.ctx.getVar("homeUrl");
        if (home) {
          await this.engine.goto(home, { waitMs: step.waitMs ?? 2000 });
        }
        const appId = await findInPaginatedList(this.page, {
          queries,
          hitTexts,
          searchLabels: step.searchLabels || ["Rechercher", "Search"],
          nextPageLabels: step.nextPageLabels || ["page suivante", "next page"],
          firstPageLabels: step.firstPageLabels || ["première page", "first page"],
          maxPages: step.maxPages || 40,
        });
        if (appId) {
          await this.ctx.onAppId?.(appId);
          this.log(`  existing appId=${appId}`);
          const skip = String(step.onFound || "");
          const m = skip.match(/^skip-until-after:(.+)$/);
          if (m) {
            const targetOp = m[1];
            const idx = list.findIndex((s, j) => j >= i && s.op === targetOp);
            if (idx >= 0) {
              this.log(`  skip create form → after ${targetOp}`);
              i = idx + 1;
              continue;
            }
          }
        } else {
          this.log("  not listed — continue flow");
        }
        i++;
        continue;
      }

      if (op === "goto") {
        await this.engine.goto(this.ctx.subst(step.value), {
          waitMs: step.waitMs ?? 1500,
        });
        i++;
        continue;
      }

      if (op === "wait") {
        await this.engine.wait(Number(step.value || step.waitMs || 1000));
        i++;
        continue;
      }

      if (op === "fill") {
        const ok = await this.engine.fill(resolved, value);
        if (!ok) this.warn(`  skip fill: ${name}`);
        i++;
        continue;
      }

      if (op === "uncheck") {
        const ok = await this.engine.uncheck(resolved);
        if (!ok) this.warn(`  skip uncheck: ${name}`);
        i++;
        continue;
      }

      if (op === "click" || op === "check") {
        const ok =
          op === "check"
            ? await this.engine.check(resolved)
            : await this.engine.click(resolved);
        if (!ok) this.warn(`  skip ${op}: ${name}`);
        const waitMs = step.waitMs ?? 800;
        await this.engine.wait(waitMs);
        if (step.waitForUrl) {
          await this.engine
            .waitForUrl(step.waitForUrl, {
              timeoutMs: step.waitForUrlTimeoutMs ?? 45000,
            })
            .catch(() => {});
        }
        i++;
        continue;
      }

      if (op === "capture-app-id") {
        const appId =
          (value && /^\d+$/.test(String(value)) ? String(value) : null) ||
          (await this.engine.captureAppId({
            timeoutMs: step.timeoutMs ?? 20000,
            tryDashboard: step.tryDashboard !== false,
          }));
        if (!appId) {
          throw new Error(
            `appId not found — url=${this.engine.url()}. ` +
              "Create may not have submitted, or open the app and run bootstrap.",
          );
        }
        await this.ctx.onAppId?.(appId);
        this.log(`  appId=${appId}`);
        i++;
        continue;
      }

      this.warn(`  unknown op ${op}`);
      i++;
    }
  }
}
