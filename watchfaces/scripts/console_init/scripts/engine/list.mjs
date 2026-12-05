/**
 * Paginated list helpers (search box + next/prev page).
 * Play Console home rows: package text is not navigable — open via the
 * "Afficher …" / arrow link whose href contains /app/<appId>/.
 */
import { extractAppIdFromUrl } from "./url.mjs";

function escapeRe(s) {
  return String(s).replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
}

function searchBox(page, labels = ["Rechercher", "Search"]) {
  const exact = new RegExp(`^(${labels.map(escapeRe).join("|")})$`, "i");
  const ariaSel = labels.map((l) => `input[aria-label="${l}"]`).join(", ");
  return page.getByRole("textbox", { name: exact }).or(page.locator(ariaSel));
}

async function clearSearch(page, searchLabels) {
  const box = searchBox(page, searchLabels);
  if (!(await box.first().isVisible().catch(() => false))) return;
  await box.first().fill("");
  const close = page.getByRole("button", { name: /close|effacer|clear/i }).first();
  if (await close.isVisible().catch(() => false)) {
    await close.click().catch(() => {});
  }
  await page.waitForTimeout(600);
}

/** Row that contains the package or app title. */
function rowForHit(page, text) {
  // Prefer table rows; fall back to any block containing the text.
  return page
    .locator("tr")
    .filter({ hasText: text })
    .or(page.locator("home-app-info, [debug-id='app-package-name']").locator("xpath=ancestor::tr[1]"))
    .filter({ hasText: text })
    .first();
}

/**
 * Open app from a list row: use the dashboard link (Afficher / View / arrow).
 * Returns appId from href (reliable even if navigation is slow).
 */
async function openRowApp(page, row) {
  const link = row
    .locator('a[href*="/app/"]')
    .or(row.getByRole("link", { name: /afficher|view|open|voir/i }))
    .first();
  if (!(await link.isVisible().catch(() => false))) {
    // last resort: click first visible text in row (often fails to navigate)
    return null;
  }
  const href = (await link.getAttribute("href").catch(() => "")) || "";
  const fromHref = extractAppIdFromUrl(href);
  await link.click();
  await page.waitForTimeout(2000);
  try {
    await page.waitForURL(/\/app\/\d+/, { timeout: 10000 });
  } catch {
    /* href id is enough */
  }
  return extractAppIdFromUrl(page.url()) || fromHref;
}

async function findVisibleHitTexts(page, texts) {
  for (const t of texts) {
    const loc = page.getByText(t, { exact: t.includes(".") }).first();
    if (await loc.isVisible().catch(() => false)) return t;
    // title may have multiple nodes — take any visible
    const soft = page.getByText(t, { exact: false });
    const n = await soft.count().catch(() => 0);
    for (let i = 0; i < n; i++) {
      if (await soft.nth(i).isVisible().catch(() => false)) return t;
    }
  }
  return null;
}

/**
 * Find a row by search queries and/or walking pagination, then open it.
 * @returns {Promise<string|null>} appId or null
 */
export async function findInPaginatedList(
  page,
  {
    queries = [],
    hitTexts = [],
    searchLabels = ["Rechercher", "Search"],
    nextPageLabels = ["page suivante", "next page"],
    firstPageLabels = ["première page", "first page"],
    maxPages = 40,
  } = {},
) {
  const qlist = [...new Set(queries.filter(Boolean).map(String))];
  const hits = [
    ...new Set((hitTexts.length ? hitTexts : queries).filter(Boolean).map(String)),
  ];
  if (!qlist.length && !hits.length) return null;

  const tryOpenFromPage = async () => {
    const matched = await findVisibleHitTexts(page, hits);
    if (!matched) return null;
    const row = rowForHit(page, matched);
    if (!(await row.isVisible().catch(() => false))) return null;
    return openRowApp(page, row);
  };

  const box = searchBox(page, searchLabels);
  if (qlist.length && (await box.first().isVisible().catch(() => false))) {
    for (const q of qlist) {
      await box.first().fill("");
      await box.first().fill(q);
      await page.waitForTimeout(1500);
      const id = await tryOpenFromPage();
      if (id) return id;
    }
    await clearSearch(page, searchLabels);
  }

  const firstRe = new RegExp(firstPageLabels.map(escapeRe).join("|"), "i");
  const first = page.getByRole("button", { name: firstRe });
  if (await first.isEnabled().catch(() => false)) {
    await first.click();
    await page.waitForTimeout(1000);
  }

  const nextRe = new RegExp(nextPageLabels.map(escapeRe).join("|"), "i");
  for (let i = 0; i < maxPages; i++) {
    const id = await tryOpenFromPage();
    if (id) return id;
    const next = page.getByRole("button", { name: nextRe });
    if (!(await next.isEnabled().catch(() => false))) break;
    await next.click();
    await page.waitForTimeout(1200);
  }
  return null;
}

export async function findExistingAppInList(page, { appName, packageName } = {}) {
  return findInPaginatedList(page, {
    queries: [packageName, appName, packageName?.split(".").pop()].filter(Boolean),
    hitTexts: [packageName, appName].filter(Boolean),
  });
}
