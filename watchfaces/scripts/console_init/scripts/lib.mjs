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
/** Play Console all-apps home (app-list redirects here; list is paginated). */
export const CONSOLE_HOME =
  `https://play.google.com/console/u/0/developers/${DEVELOPER_ID}/home`;

export { extractAppIdFromUrl } from "./engine/url.mjs";
export { findExistingAppInList } from "./engine/list.mjs";

export function requireSlug(args, { flag = "--slug" } = {}) {
  const slug = args?.slug || args?._?.[0];
  if (!slug || typeof slug !== "string") {
    throw new Error(
      `Missing ${flag} <slug>.\n` +
        `Create a config first: npm run init-config -- --slug <slug>`,
    );
  }
  return slug;
}

export function loadConfig(slug) {
  const file = path.join(CONFIGS_DIR, `${slug}.json`);
  if (!fs.existsSync(file)) {
    throw new Error(
      `Missing config: ${file}\n` +
        `Create it with: npm run init-config -- --slug ${slug}`,
    );
  }
  return JSON.parse(fs.readFileSync(file, "utf8"));
}

/** Prefer flows/<slug>.<kind>.json, else stable flows/_<kind>.flow.json. */
export function resolveFlowPath(slug, kind, { override, recordingsDir = RECORDINGS_DIR } = {}) {
  if (override) return path.resolve(String(override));
  const names =
    kind === "declarations"
      ? [`${slug}.declarations.flow.json`, `_declarations.flow.json`]
      : kind === "paid-app"
        ? [`${slug}.paid-app.flow.json`, `_paid-app.flow.json`]
        : kind === "store-settings"
          ? [`${slug}.store-settings.flow.json`, `_store-settings.flow.json`]
          : [`${slug}.flow.json`, `_create.flow.json`];
  for (const name of names) {
    for (const dir of [path.join(INIT_ROOT, "flows"), recordingsDir]) {
      const cand = path.join(dir, name);
      if (fs.existsSync(cand)) return cand;
    }
  }
  return null;
}

export function saveConfig(slug, data) {
  const file = path.join(CONFIGS_DIR, `${slug}.json`);
  fs.writeFileSync(file, `${JSON.stringify(data, null, 2)}\n`, "utf8");
  return file;
}

export function listingManifestPath(slug, version = "1.0.0") {
  return path.join(
    REPO_ROOT,
    "doc/playstore/watchfaces",
    slug,
    "listings",
    version,
    "manifest.json",
  );
}

function localesFromConfig(cfg) {
  const raw = cfg?.storeListing?.locales;
  if (Array.isArray(raw) && raw.length) {
    return raw.map((loc) => {
      if (typeof loc === "string") {
        const playLocale = loc;
        const lang = playLocale.split("-")[0] || "en";
        return { lang, playLocale, wearScreenshots: 4, phoneScreenshots: 0 };
      }
      return {
        lang: loc.lang || String(loc.playLocale || "en").split("-")[0],
        playLocale: loc.playLocale || loc.lang || "en-US",
        wearScreenshots: loc.wearScreenshots ?? 4,
        phoneScreenshots: loc.phoneScreenshots ?? 0,
      };
    });
  }
  return [
    { lang: "en", playLocale: "en-US", wearScreenshots: 4, phoneScreenshots: 0 },
    { lang: "fr", playLocale: "fr-FR", wearScreenshots: 4, phoneScreenshots: 0 },
  ];
}

/**
 * Create doc/playstore/watchfaces/<slug>/listings/<version>/manifest.json
 * if missing (skeleton from console config). Returns { manifestPath, created, data }.
 */
export function ensureListingManifest(slug, cfg = null) {
  const config = cfg || (fs.existsSync(path.join(CONFIGS_DIR, `${slug}.json`))
    ? loadConfig(slug)
    : null);
  const version =
    (config?.storeListing?.listingsDir || "").match(/listings\/([^/]+)/)?.[1] ||
    "1.0.0";
  const manifestPath = listingManifestPath(slug, version);
  if (fs.existsSync(manifestPath)) {
    return {
      manifestPath,
      created: false,
      data: JSON.parse(fs.readFileSync(manifestPath, "utf8")),
    };
  }

  const packageName =
    config?.package || `fr.geoking.face.${slug}`;
  const base = `doc/playstore/watchfaces/${slug}/listings/${version}`;
  const data = {
    package: packageName,
    version,
    slug,
    locales: localesFromConfig(config),
    icon: `${base}/_assets/icon-512.png`,
    featureGraphic: `${base}/_assets/feature-graphic.png`,
  };

  const appId = config?.playConsole?.appId;
  const optInUrl = config?.playConsole?.optInUrl || "";
  const developerId = config?.developerId || config?.playConsole?.developerId || DEVELOPER_ID;
  if (appId && /^\d+$/.test(String(appId))) {
    data.playConsole = buildPlayConsoleBlock({
      developerId,
      appId,
      optInUrl,
    });
  }

  fs.mkdirSync(path.dirname(manifestPath), { recursive: true });
  fs.writeFileSync(manifestPath, `${JSON.stringify(data, null, 2)}\n`, "utf8");
  return { manifestPath, created: true, data };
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
  const { manifestPath, data } = ensureListingManifest(slug);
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
