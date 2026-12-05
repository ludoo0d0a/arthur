import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const HERE = path.dirname(fileURLToPath(import.meta.url));
export const INIT_ROOT = path.resolve(HERE, "..");
export const REPO_ROOT = path.resolve(INIT_ROOT, "../../..");
export const CONFIGS_DIR = path.join(INIT_ROOT, "configs");
export const PROFILE_DIR = path.join(INIT_ROOT, "profile");
export const RECORDINGS_DIR = path.join(INIT_ROOT, "recordings");
export const DEVELOPER_ID = "8648842673731499425";
export const CONSOLE_HOME =
  "https://play.google.com/console/u/0/developers/8648842673731499425/app-list";

export function loadConfig(slug) {
  const file = path.join(CONFIGS_DIR, `${slug}.json`);
  if (!fs.existsSync(file)) {
    throw new Error(`Missing config: ${file}\nCopy configs/seasons.json → configs/${slug}.json and edit.`);
  }
  return JSON.parse(fs.readFileSync(file, "utf8"));
}

export function saveConfig(slug, data) {
  const file = path.join(CONFIGS_DIR, `${slug}.json`);
  fs.writeFileSync(file, `${JSON.stringify(data, null, 2)}\n`, "utf8");
  return file;
}

export function listingManifestPath(slug) {
  return path.join(
    REPO_ROOT,
    "doc/playstore/watchfaces",
    slug,
    "listings/1.0.0/manifest.json",
  );
}

export function buildPlayConsoleBlock({
  developerId = DEVELOPER_ID,
  appId,
  optInUrl = "",
}) {
  if (!appId || !/^\d+$/.test(String(appId))) {
    throw new Error(`Invalid appId (digits only expected): ${appId}`);
  }
  const base = `https://play.google.com/console/u/0/developers/${developerId}/app/${appId}`;
  const block = {
    developerId: String(developerId),
    appId: String(appId),
    dashboard: `${base}/app-dashboard`,
    storeListing: `${base}/main-store-listing`,
    appContent: `${base}/app-content/overview`,
    releases: `${base}/releases/overview`,
    publishing: `${base}/publishing`,
    internalTesting: `${base}/tracks/internal-testing`,
  };
  if (optInUrl) {
    block.optInUrl = optInUrl;
  }
  return block;
}

export function writeListingPlayConsole(slug, { appId, optInUrl = "", developerId = DEVELOPER_ID }) {
  const manifestPath = listingManifestPath(slug);
  if (!fs.existsSync(manifestPath)) {
    throw new Error(`Missing listing manifest: ${manifestPath}`);
  }
  const data = JSON.parse(fs.readFileSync(manifestPath, "utf8"));
  const prev = data.playConsole && typeof data.playConsole === "object" ? data.playConsole : {};
  data.playConsole = {
    ...buildPlayConsoleBlock({ developerId, appId, optInUrl: optInUrl || prev.optInUrl || "" }),
  };
  if (!data.playConsole.optInUrl && prev.optInUrl) {
    data.playConsole.optInUrl = prev.optInUrl;
  }
  if (!data.playConsole.optInUrl) {
    delete data.playConsole.optInUrl;
  }
  fs.writeFileSync(manifestPath, `${JSON.stringify(data, null, 2)}\n`, "utf8");
  return { manifestPath, playConsole: data.playConsole };
}

export function parseArgs(argv) {
  const out = { _: [] };
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === "--") continue;
    if (a.startsWith("--")) {
      const key = a.slice(2);
      const next = argv[i + 1];
      if (next && !next.startsWith("--")) {
        out[key] = next;
        i++;
      } else {
        out[key] = true;
      }
    } else {
      out._.push(a);
    }
  }
  return out;
}

export function ensureProfileDir() {
  fs.mkdirSync(PROFILE_DIR, { recursive: true });
  return PROFILE_DIR;
}

export function cdpPort() {
  return Number(process.env.PLAY_CONSOLE_CDP_PORT || 9222);
}

export async function cdpEndpoint(port = cdpPort()) {
  const url = `http://127.0.0.1:${port}/json/version`;
  try {
    const res = await fetch(url);
    if (!res.ok) return null;
    const data = await res.json();
    return data.webSocketDebuggerUrl || `http://127.0.0.1:${port}`;
  } catch {
    return null;
  }
}

/** Prefer attaching to ./login.sh Chrome (keeps Google session). */
export async function connectConsoleBrowser(chromium) {
  const port = cdpPort();
  const endpoint = await cdpEndpoint(port);
  if (!endpoint) {
    throw new Error(
      `No Chrome CDP on :${port}. Run ./login.sh, sign in, LEAVE Chrome open, then retry.`,
    );
  }
  console.log(`Connecting over CDP :${port} …`);
  const browser = await chromium.connectOverCDP(`http://127.0.0.1:${port}`);
  const context = browser.contexts()[0] || (await browser.newContext());
  const page = context.pages().find((p) => /play\.google\.com|accounts\.google/.test(p.url()))
    || context.pages()[0]
    || (await context.newPage());
  return { browser, context, page, via: "cdp" };
}
