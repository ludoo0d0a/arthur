#!/usr/bin/env node
/**
 * Full console_init pipeline: create → declarations → store-settings → paid-app → listing.
 * Starts from the beginning each time; skips stages already done (see flows/_pipeline.json).
 *
 *   node scripts/replay-pipeline.mjs --slug <slug>
 *   node scripts/replay-pipeline.mjs --slug <slug> --force
 *   node scripts/replay-pipeline.mjs --slug <slug> --from declarations
 *   node scripts/replay-pipeline.mjs --slug <slug> --only listing
 */
import fs from "node:fs";
import path from "node:path";
import { spawnSync } from "node:child_process";
import { chromium } from "playwright";
import {
  loadConfig,
  requireSlug,
  parseArgs,
  ensureProfileDir,
  saveConfig,
  connectConsoleBrowser,
  INIT_ROOT,
  REPO_ROOT,
} from "./lib.mjs";
import { runFlow } from "./run-flow.mjs";
import { runPendingDeclarations } from "./fill-declarations.mjs";
import { runStoreSettings } from "./fill-store-settings.mjs";

const args = parseArgs(process.argv.slice(2));
const slug = requireSlug(args);
const force = Boolean(args.force || args["no-skip"]);
const fromId = args.from || null;
const onlyId = args.only || null;

const pipelinePath = path.join(INIT_ROOT, "flows", "_pipeline.json");
const pipeline = JSON.parse(fs.readFileSync(pipelinePath, "utf8"));

function hasAppId(cfg) {
  const id = cfg?.playConsole?.appId;
  return Boolean(id && /^\d{6,}$/.test(String(id)));
}

function getPath(obj, dotted) {
  return String(dotted)
    .split(".")
    .reduce((o, k) => (o == null ? undefined : o[k]), obj);
}

/** Evaluate skipIf / requires tokens against config. */
function evalFlag(cfg, token) {
  const t = String(token || "").trim();
  if (!t) return false;
  if (t === "hasAppId") return hasAppId(cfg);
  if (t.includes("=")) {
    const [left, right] = t.split("=");
    return String(getPath(cfg, left) ?? "") === right;
  }
  return Boolean(getPath(cfg, t));
}

function shouldSkip(cfg, stage) {
  if (force) return false;
  // --from / --only declarations: always live-check pending Commencer buttons
  if (
    stage.kind === "live-declarations" &&
    (fromId === "declarations" || onlyId === "declarations")
  ) {
    return false;
  }
  const expr = stage.skipIf;
  if (!expr || !String(expr).trim()) return false;
  // OR of alternatives separated by |
  return String(expr)
    .split("|")
    .some((part) => evalFlag(cfg, part.trim()));
}

function requiresMet(cfg, stage) {
  for (const r of stage.requires || []) {
    if (!evalFlag(cfg, r)) return false;
  }
  return true;
}

function markDone(cfg, stage) {
  const mark = stage.mark;
  if (!mark) return cfg;
  const next = { ...cfg, initStatus: { ...(cfg.initStatus || {}) } };
  if (mark.startsWith("initStatus.")) {
    const key = mark.slice("initStatus.".length);
    next.initStatus[key] = "done";
  } else if (mark.includes(".")) {
    const [root, key] = mark.split(".");
    next[root] = { ...(next[root] || {}), [key]: "done" };
  }
  // Mirror legacy status fields used by skipIf
  if (stage.id === "store-settings") {
    next.storeSettings = { ...(next.storeSettings || {}), status: "set" };
  }
  if (stage.id === "paid-app") {
    next.pricing = { ...(next.pricing || {}), status: "set" };
  }
  if (stage.id === "listing") {
    next.storeListing = { ...(next.storeListing || {}), status: "uploaded" };
  }
  if (stage.id === "create" && hasAppId(next)) {
    next.initStatus.create = "done";
  }
  saveConfig(slug, next);
  return next;
}

function selectStages(stages) {
  let list = [...stages];
  if (onlyId) {
    list = list.filter((s) => s.id === onlyId);
    if (!list.length) throw new Error(`Unknown --only ${onlyId}`);
    return list;
  }
  if (fromId) {
    const idx = list.findIndex((s) => s.id === fromId);
    if (idx < 0) throw new Error(`Unknown --from ${fromId}`);
    list = list.slice(idx);
  }
  return list;
}

async function runApiStage(stage, cfg) {
  const script = path.join(INIT_ROOT, "scripts", stage.script || "listing-via-api.mjs");
  if (!fs.existsSync(script)) {
    throw new Error(`Missing API script: ${script}`);
  }
  console.log(`\n$ node ${path.relative(REPO_ROOT, script)} --slug ${slug}`);
  const r = spawnSync(process.execPath, [script, "--slug", slug], {
    cwd: REPO_ROOT,
    encoding: "utf8",
    stdio: "inherit",
  });
  // Exit 10 = soft skip (e.g. listing assets/screenshots not ready yet)
  if (r.status === 10) {
    return { cfg, skipped: true };
  }
  if (r.status !== 0) {
    throw new Error(`API stage ${stage.id} failed (exit ${r.status})`);
  }
  return { cfg, skipped: false };
}

async function main() {
  ensureProfileDir();
  let cfg = loadConfig(slug);
  const stages = selectStages(pipeline.stages || []);

  console.log(`## Full pipeline — ${cfg.appName} (${cfg.package})`);
  console.log(`stages: ${stages.map((s) => s.id).join(" → ")}`);
  if (force) console.log("force: skip disabled");
  console.log();

  const needsCdp = stages.some(
    (s) =>
      (s.kind === "flow" ||
        s.kind === "live-declarations" ||
        s.kind === "live-store-settings") &&
      requiresMet(cfg, s) &&
      !shouldSkip(cfg, s),
  );
  let session = { browser: null, context: null, page: null };
  if (needsCdp) {
    const conn = await connectConsoleBrowser(chromium);
    conn.page.setDefaultTimeout(25000);
    session = conn;
  }

  try {
    for (const stage of stages) {
      console.log(`\n=== ${stage.id}: ${stage.title} ===`);

      if (!requiresMet(cfg, stage)) {
        console.log(`  blocked — requires ${JSON.stringify(stage.requires)}`);
        if (stage.requires?.includes("hasAppId") && !hasAppId(cfg)) {
          throw new Error(
            `Need playConsole.appId before ${stage.id}. Run create stage or bootstrap.`,
          );
        }
        continue;
      }

      if (shouldSkip(cfg, stage)) {
        console.log(`  skip (already done: ${stage.skipIf})`);
        cfg = markDone(cfg, stage); // ensure initStatus mirrors legacy flags
        continue;
      }

      if (stage.kind === "live-declarations") {
        if (!session.browser) {
          const conn = await connectConsoleBrowser(chromium);
          conn.page.setDefaultTimeout(30000);
          session = conn;
        }
        const result = await runPendingDeclarations({
          slug,
          cfg,
          page: session.page,
          browser: session.browser,
          keepOpen: true,
        });
        session.page = result.page || session.page;
        cfg = loadConfig(slug);
        if (result.done) {
          cfg = markDone(cfg, stage);
          console.log(`  ✓ ${stage.id} done (no pending Commencer)`);
        } else {
          console.warn(
            `  ⚠ ${stage.id} incomplete — attention=${result.attentionRemaining} commencer=${result.commencerRemaining}`,
          );
          throw new Error(
            `Declarations still pending (Attention requise / Commencer remaining). Re-run --from declarations.`,
          );
        }
      } else if (stage.kind === "live-store-settings") {
        if (!session.browser) {
          const conn = await connectConsoleBrowser(chromium);
          conn.page.setDefaultTimeout(30000);
          session = conn;
        }
        const result = await runStoreSettings({
          slug,
          cfg,
          page: session.page,
          browser: session.browser,
          keepOpen: true,
        });
        session.page = result.page || session.page;
        cfg = result.cfg || loadConfig(slug);
        cfg = markDone(cfg, stage);
        console.log(`  ✓ ${stage.id} done (category + contact verified)`);
      } else if (stage.kind === "flow") {
        if (!session.browser) {
          const conn = await connectConsoleBrowser(chromium);
          conn.page.setDefaultTimeout(25000);
          session = conn;
        }
        const result = await runFlow({
          slug,
          flowKind: stage.flowKind,
          browser: session.browser,
          context: session.context,
          page: session.page,
          keepOpen: true,
        });
        cfg = result.cfg || loadConfig(slug);
        session.page = result.page || session.page;
        cfg = markDone(cfg, stage);
        console.log(`  ✓ ${stage.id} done`);
      } else if (stage.kind === "api") {
        if (session.browser) {
          await session.browser.close().catch(() => {});
          session = { browser: null, context: null, page: null };
        }
        const apiResult = await runApiStage(stage, cfg);
        cfg = apiResult.cfg || loadConfig(slug);
        if (apiResult.skipped) {
          console.log(`  ⊘ ${stage.id} skipped (assets not ready — not marked done)`);
        } else {
          cfg = markDone(loadConfig(slug), stage);
          console.log(`  ✓ ${stage.id} done`);
        }
      } else {
        throw new Error(`Unknown stage kind: ${stage.kind}`);
      }
    }

    console.log("\n## Pipeline finished");
    console.log(`initStatus: ${JSON.stringify(loadConfig(slug).initStatus || {}, null, 2)}`);
  } finally {
    if (session.browser) {
      await session.browser.close().catch(() => {});
      console.log("Done — Chrome left open (CDP disconnect only).");
    }
  }
}

main().catch((e) => {
  console.error(e);
  process.exit(1);
});
