/**
 * Shared single-flow runner (CDP). Used by replay-flow.mjs and replay-pipeline.mjs.
 */
import fs from "node:fs";
import { chromium } from "playwright";
import {
  loadConfig,
  resolveFlowPath,
  persistPlayConsoleAppId,
  DEVELOPER_ID,
  CONSOLE_HOME,
  connectConsoleBrowser,
} from "./lib.mjs";
import { FlowRunner } from "./engine/index.mjs";

export function makeSubst(cfg, resolveAppId) {
  return (s) => {
    if (s == null) return s;
    return String(s)
      .replaceAll("{{appName}}", cfg.appName || "")
      .replaceAll("{{package}}", cfg.package || "")
      .replaceAll("{{slug}}", cfg.slug || "")
      .replaceAll("{{developerId}}", String(cfg.developerId || DEVELOPER_ID))
      .replaceAll("{{homeUrl}}", CONSOLE_HOME)
      .replaceAll("{{appId}}", resolveAppId());
  };
}

/**
 * @param {object} opts
 * @param {string} opts.slug
 * @param {string} [opts.flowKind] create|declarations|store-settings|paid-app
 * @param {string} [opts.flowPath]
 * @param {import('playwright').Browser} [opts.browser] reuse CDP browser
 * @param {import('playwright').BrowserContext} [opts.context]
 * @param {import('playwright').Page} [opts.page]
 * @param {boolean} [opts.keepOpen] leave CDP connected (default true when browser passed)
 */
export async function runFlow({
  slug,
  flowKind = "create",
  flowPath: flowOverride,
  browser: existingBrowser,
  context: existingContext,
  page: existingPage,
  keepOpen,
} = {}) {
  let cfg = loadConfig(slug);
  const flowPath = resolveFlowPath(slug, flowKind, { override: flowOverride });
  if (!flowPath) {
    throw new Error(
      `Missing flow for ${slug} kind=${flowKind}. Record or add flows/_${flowKind === "create" ? "create" : flowKind}.flow.json`,
    );
  }
  const flow = JSON.parse(fs.readFileSync(flowPath, "utf8"));

  const resolveAppId = () => {
    const fromCfg = cfg.playConsole?.appId;
    if (fromCfg && /^\d+$/.test(String(fromCfg))) return String(fromCfg);
    return "";
  };

  const needsAppId = JSON.stringify(flow).includes("{{appId}}");
  if (
    needsAppId &&
    !resolveAppId() &&
    !(flow.steps || []).some(
      (s) => s.op === "capture-app-id" || s.op === "find-existing-app",
    )
  ) {
    throw new Error(
      `Flow needs {{appId}} but configs/${slug}.json has no numeric playConsole.appId.`,
    );
  }

  console.log(`Replay ${flowPath} (${flow.steps?.length || 0} steps)`);
  console.log(`config: ${cfg.appName} / ${cfg.package}`);

  let browser = existingBrowser;
  let context = existingContext;
  let page = existingPage;
  let ownsBrowser = false;

  if (!browser || !page) {
    const conn = await connectConsoleBrowser(chromium);
    browser = conn.browser;
    context = conn.context;
    page = conn.page;
    ownsBrowser = true;
  }
  page.setDefaultTimeout(25000);

  const subst = makeSubst(cfg, resolveAppId);
  const runner = new FlowRunner(page, context, {
    getVar: (k) => {
      if (k === "package") return cfg.package || "";
      if (k === "appName") return cfg.appName || "";
      if (k === "slug") return cfg.slug || "";
      if (k === "appId") return resolveAppId();
      if (k === "homeUrl") return CONSOLE_HOME;
      if (k === "developerId") return String(cfg.developerId || DEVELOPER_ID);
      return "";
    },
    subst,
    onAppId: async (appId) => {
      const saved = persistPlayConsoleAppId(slug, appId, {
        cfg,
        developerId: cfg.developerId || DEVELOPER_ID,
      });
      cfg = saved.cfg;
    },
    log: console.log,
    warn: console.warn,
  });

  const shouldClose = keepOpen === false || (ownsBrowser && keepOpen !== true);
  try {
    await runner.run(flow.steps || []);
    return { cfg, flowPath, page: runner.page, browser, context };
  } finally {
    if (shouldClose && ownsBrowser) {
      await browser.close().catch(() => {});
    }
  }
}
