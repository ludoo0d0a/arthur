export function extractAppIdFromUrl(url) {
  const m = String(url).match(/\/app\/(\d+)(?:\/|$)/);
  return m ? m[1] : null;
}
