/**
 * Paginated list helpers (search box + next/prev page).
 * Labels come from caller / flow JSON — engine stays locale-agnostic via alts.
 */
import { extractAppIdFromUrl } from "./url.mjs";

function searchBox(page, labels = ["Rechercher", "Search"]) {
  const exact = new RegExp(`^(${labels.map(escapeRe).join("|")})$`, "i");
  const ariaSel = labels.map((l) => `input[aria-label="${l}"]`).join(", ");
  return page.getByRole("textbox", { name: exact }).or(page.locator(ariaSel));
}

function escapeRe(s) {
  return String(s).replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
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

/**
 * Find a row by search queries and/or walking pagination, then click it.
 * @returns {Promise<string|null>} appId from URL after click, or null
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
  const hits = [...new Set((hitTexts.length ? hitTexts : queries).filter(Boolean).map(String))];
  if (!qlist.length && !hits.length) return null;

  const visibleHit = async () => {
    for (const t of hits) {
      // package names look like a.b.c → exact; titles → substring
      const exact = /\.[a-z0-9_]+$/i.test(t) && t.includes(".");
      const loc = page.getByText(t, { exact }).first();
      if (await loc.isVisible().catch(() => false)) return loc;
    }
    return null;
  };

  const box = searchBox(page, searchLabels);
  if (qlist.length && (await box.first().isVisible().catch(() => false))) {
    for (const q of qlist) {
      await box.first().fill("");
      await box.first().fill(q);
      await page.waitForTimeout(1200);
      const hit = await visibleHit();
      if (hit) {
        await hit.click();
        await page.waitForTimeout(2500);
        const id = extractAppIdFromUrl(page.url());
        if (id) return id;
      }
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
    const hit = await visibleHit();
    if (hit) {
      await hit.click();
      await page.waitForTimeout(2500);
      const id = extractAppIdFromUrl(page.url());
      if (id) return id;
    }
    const next = page.getByRole("button", { name: nextRe });
    if (!(await next.isEnabled().catch(() => false))) break;
    await next.click();
    await page.waitForTimeout(1200);
  }
  return null;
}

/** @deprecated keep for callers expecting old name */
export async function findExistingAppInList(page, { appName, packageName } = {}) {
  return findInPaginatedList(page, {
    queries: [packageName, appName].filter(Boolean),
    hitTexts: [packageName, appName].filter(Boolean),
  });
}
