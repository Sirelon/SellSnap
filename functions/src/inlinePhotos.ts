/**
 * Seller photos live here (PhotoUploaderModule.mobile.kt). Only this bucket is fetched, so a request
 * body cannot make the proxy call any other address.
 */
const PHOTO_ORIGIN = "https://firebasestorage.googleapis.com";
const PHOTO_PATH_PREFIX = "/v0/b/sellsnap-6e85c.firebasestorage.app/o/";
const PHOTO_TIMEOUT_MS = 15_000;
/** The app uploads 1280 px JPEGs well under 1 MB; anything this large is not one of them. */
const MAX_PHOTO_BYTES = 8 * 1024 * 1024;

/** `URL` drops the default port: iOS download URLs say `googleapis.com:443`, Android ones do not. */
function isSellerPhoto(value: unknown): boolean {
  if (typeof value !== "string" || !URL.canParse(value)) return false;
  const url = new URL(value);
  return url.origin === PHOTO_ORIGIN && url.pathname.startsWith(PHOTO_PATH_PREFIX);
}

async function toDataUrl(url: string): Promise<string> {
  const response = await fetch(url, { redirect: "error", signal: AbortSignal.timeout(PHOTO_TIMEOUT_MS) });
  const type = response.headers.get("content-type")?.split(";")[0] ?? "";
  const length = Number(response.headers.get("content-length") ?? 0);
  if (!response.ok || !type.startsWith("image/") || length > MAX_PHOTO_BYTES) {
    await response.body?.cancel();
    throw new Error(`Photo not usable: HTTP ${response.status}, ${type}, ${length} bytes`);
  }
  return `data:${type};base64,${Buffer.from(await response.arrayBuffer()).toString("base64")}`;
}

/**
 * Replaces the seller's photo URLs in a Decisions request with base64 data URLs, in place. OpenAI's
 * own download of them gave up after ~2 s ("Unable to download the image before the timeout", HTTP
 * 400), which failed the whole attribute fill (SIR-215). The endpoint takes "inline base64 data URLs
 * or publicly accessible HTTP or HTTPS URLs"
 * (https://developers.openai.com/api/docs/guides/decisions). A photo that cannot be fetched keeps
 * its URL, so OpenAI still gets to try. Returns how many were replaced and how many failed.
 */
export async function inlinePhotos(body: any): Promise<{ inlined: number; failed: number }> {
  const parts: any[] = (Array.isArray(body.input) ? body.input : [])
    .flatMap((item: any) => (Array.isArray(item?.content) ? item.content : []))
    .filter((part: any) => isSellerPhoto(part?.image_url));
  const results = await Promise.allSettled(
    parts.map(async (part) => {
      part.image_url = await toDataUrl(part.image_url);
    }),
  );
  const failed = results.filter((result) => result.status === "rejected").length;
  return { inlined: results.length - failed, failed };
}
