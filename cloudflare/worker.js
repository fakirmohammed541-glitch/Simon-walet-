/**
 * Simon Wallet AdMob SSV bridge for Cloudflare Workers.
 *
 * Required secret: GCP_SERVICE_ACCOUNT_JSON (service-account JSON for the
 * Firebase project, with Firestore access). Never commit this secret.
 * Optional vars: FIRESTORE_DATABASE_ID, GOOGLE_KEYS_URL.
 */
const DATABASE_ID = "ai-studio-android-simonwal-fba81c3f-3b65-4324-9cc4-18f138c0af09";
const GOOGLE_KEYS_URL = "https://gstatic.com/admob/reward/verifier-keys.json";
const PROJECT_ID = "gen-lang-client-0653998105";
const API_ROOT = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/${DATABASE_ID}/documents`;
let cachedToken = null;
let cachedTokenExpiry = 0;

function b64urlBytes(value) {
  const normalized = value.replace(/-/g, "+").replace(/_/g, "/");
  const padded = normalized + "=".repeat((4 - normalized.length % 4) % 4);
  const raw = atob(padded);
  return Uint8Array.from(raw, (c) => c.charCodeAt(0));
}
function b64urlText(value) {
  return btoa(String.fromCharCode(...new TextEncoder().encode(value)))
    .replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
}
function pemBytes(pem) {
  const body = pem.replace(/-----BEGIN (?:RSA )?PRIVATE KEY-----|-----END (?:RSA )?PRIVATE KEY-----|-----BEGIN PUBLIC KEY-----|-----END PUBLIC KEY-----|\s/g, "");
  const raw = atob(body);
  return Uint8Array.from(raw, (c) => c.charCodeAt(0));
}
function jsonResponse(status, message) {
  return new Response(message, { status, headers: { "content-type": "text/plain; charset=utf-8" } });
}
function getParam(params, name) {
  return params.get(name);
}
function derEcdsaToRaw(signature) {
  // AdMob sends an ASN.1 DER ECDSA signature; WebCrypto expects r || s.
  let offset = 0;
  if (signature[offset++] !== 0x30) throw new Error("Invalid ECDSA signature sequence");
  let sequenceLength = signature[offset++];
  if (sequenceLength & 0x80) {
    const count = sequenceLength & 0x7f;
    if (count < 1 || count > 2) throw new Error("Invalid ECDSA signature length");
    sequenceLength = 0;
    for (let i = 0; i < count; i++) sequenceLength = (sequenceLength << 8) | signature[offset++];
  }
  if (offset + sequenceLength !== signature.length) throw new Error("Invalid ECDSA signature size");
  function readInteger() {
    if (signature[offset++] !== 0x02) throw new Error("Invalid ECDSA integer");
    const length = signature[offset++];
    const value = signature.slice(offset, offset + length);
    offset += length;
    let first = 0;
    while (first < value.length - 1 && value[first] === 0) first++;
    const magnitude = value.slice(first);
    if (magnitude.length > 32) throw new Error("ECDSA integer is too large");
    const padded = new Uint8Array(32);
    padded.set(magnitude, 32 - magnitude.length);
    return padded;
  }
  const r = readInteger();
  const s = readInteger();
  if (offset !== signature.length) throw new Error("Unexpected ECDSA signature data");
  const raw = new Uint8Array(64);
  raw.set(r, 0);
  raw.set(s, 32);
  return raw;
}
async function verifySignature(rawQuery, signature, keyId, pem) {
  const marker = "&signature=";
  const index = rawQuery.indexOf(marker);
  if (index < 0 || !rawQuery.endsWith("&key_id=" + keyId)) return false;
  const payload = new TextEncoder().encode(rawQuery.slice(0, index));
  const key = await crypto.subtle.importKey(
    "spki", pemBytes(pem), { name: "ECDSA", namedCurve: "P-256" }, false, ["verify"]
  );
  return crypto.subtle.verify(
    { name: "ECDSA", hash: "SHA-256" }, key, derEcdsaToRaw(b64urlBytes(signature)), payload
  );
}
async function getGoogleAccessToken(env) {
  if (cachedToken && Date.now() < cachedTokenExpiry - 60000) return cachedToken;
  if (!env.GCP_SERVICE_ACCOUNT_JSON) throw new Error("Missing GCP_SERVICE_ACCOUNT_JSON secret");
  const account = JSON.parse(env.GCP_SERVICE_ACCOUNT_JSON);
  if (!account.client_email || !account.private_key || !account.token_uri) {
    throw new Error("Service account secret is incomplete");
  }
  const now = Math.floor(Date.now() / 1000);
  const header = b64urlText(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claims = b64urlText(JSON.stringify({
    iss: account.client_email,
    scope: "https://www.googleapis.com/auth/datastore",
    aud: account.token_uri,
    iat: now,
    exp: now + 3600
  }));
  const unsigned = header + "." + claims;
  const signingKey = await crypto.subtle.importKey(
    "pkcs8", pemBytes(account.private_key),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]
  );
  const signature = await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5", signingKey, new TextEncoder().encode(unsigned)
  );
  const assertion = unsigned + "." + btoa(String.fromCharCode(...new Uint8Array(signature)))
    .replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/g, "");
  const response = await fetch(account.token_uri, {
    method: "POST",
    headers: { "content-type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion
    })
  });
  if (!response.ok) throw new Error("Google OAuth token request failed");
  const data = await response.json();
  cachedToken = data.access_token;
  cachedTokenExpiry = Date.now() + Number(data.expires_in || 3600) * 1000;
  return cachedToken;
}
async function firestoreRequest(path, token, init = {}) {
  const response = await fetch(API_ROOT + path, {
    ...init,
    headers: {
      authorization: "Bearer " + token,
      "content-type": "application/json",
      ...(init.headers || {})
    }
  });
  const body = await response.text();
  if (!response.ok) throw new Error("Firestore API " + response.status + ": " + body.slice(0, 500));
  return body ? JSON.parse(body) : {};
}
function fieldValue(value) {
  if (typeof value === "string") return { stringValue: value };
  if (typeof value === "number") return Number.isInteger(value) ? { integerValue: String(value) } : { doubleValue: value };
  if (typeof value === "boolean") return { booleanValue: value };
  return { nullValue: null };
}
function fields(values) {
  return Object.fromEntries(Object.entries(values).map(([k, v]) => [k, fieldValue(v)]));
}
function docField(doc, key) {
  const value = doc?.fields?.[key];
  if (!value) return undefined;
  if ("stringValue" in value) return value.stringValue;
  if ("integerValue" in value) return Number(value.integerValue);
  if ("booleanValue" in value) return value.booleanValue;
  return undefined;
}
async function beginTransaction(token) {
  const data = await firestoreRequest(":beginTransaction", token, {
    method: "POST", body: JSON.stringify({ options: { readWrite: {} } })
  });
  return data.transaction;
}
async function batchGet(token, names, transaction) {
  const response = await fetch(API_ROOT + ":batchGet", {
    method: "POST",
    headers: { authorization: "Bearer " + token, "content-type": "application/json" },
    body: JSON.stringify({ documents: names, transaction })
  });
  const raw = await response.text();
  if (!response.ok) throw new Error("Firestore batchGet failed: " + raw.slice(0, 500));
  return raw.split("\n").filter(Boolean).map((line) => JSON.parse(line));
}
async function creditReward(env, token, data) {
  const { userId, adId, claimId, nonce, transactionId, adUnit, rewardPoints, title } = data;
  const base = `projects/${PROJECT_ID}/databases/${DATABASE_ID}/documents`;
  const adName = base + "/advertisements/" + adId;
  const claimName = base + "/ad_claims/" + claimId;
  const balanceName = base + "/points_balances/" + userId;
  const ledgerName = base + "/transactions/admob_" + transactionId;

  for (let attempt = 0; attempt < 3; attempt++) {
    const tx = await beginTransaction(token);
    const docs = await batchGet(token, [adName, claimName, balanceName, ledgerName], tx);
    const found = new Map(docs.map((entry) => [entry.found?.name || entry.missing, entry.found || null]));
    const adDoc = found.get(adName);
    const claimDoc = found.get(claimName);
    const balanceDoc = found.get(balanceName);
    const ledgerDoc = found.get(ledgerName);

    if (ledgerDoc || (claimDoc && docField(claimDoc, "status") === "verified")) {
      await firestoreRequest(":rollback", token, { method: "POST", body: JSON.stringify({ transaction: tx }) }).catch(() => {});
      return;
    }
    if (!adDoc || docField(adDoc, "active") !== true) throw new Error("Advertisement inactive or missing");
    const configuredUnit = String(docField(adDoc, "adUnitId") || "").trim();
    const unitSuffix = configuredUnit.split("/").pop();
    if (adUnit !== configuredUnit && adUnit !== unitSuffix) throw new Error("Ad unit mismatch");
    const daily = docField(adDoc, "oneTimePerDay") === true;
    const expectedBase = userId + "_" + adId;
    const suffix = claimId.startsWith(expectedBase + "_") ? claimId.slice(expectedBase.length + 1) : "";
    const dailyId = /^\d{8}$/.test(suffix);
    if ((daily && !dailyId) || (!daily && claimId !== expectedBase)) throw new Error("Claim ID policy mismatch");
    // Match the existing Firebase SSV handler: AdMob's signed callback is
    // authoritative, so a missing client claim may be created atomically here.
    // If the app already wrote a pending claim, every identity field must match.
    if (claimDoc && (
      docField(claimDoc, "userId") !== userId ||
      docField(claimDoc, "adId") !== adId ||
      docField(claimDoc, "claimNonce") !== nonce ||
      docField(claimDoc, "adUnitId") !== configuredUnit ||
      docField(claimDoc, "status") !== "pending_verification"
    )) throw new Error("Claim does not match callback");
    const configuredPoints = docField(adDoc, "rewardPoints");
    if (!Number.isSafeInteger(configuredPoints) || configuredPoints <= 0 || configuredPoints > 50000) {
      throw new Error("Invalid configured reward points");
    }

    const writes = [];
    const claimFields = {
      userId, adId, adUnitId: configuredUnit, requestedPoints: configuredPoints,
      status: "verified", claimNonce: nonce
    };
    writes.push({
      update: { name: claimName, fields: fields(claimFields) },
      updateMask: { fieldPaths: Object.keys(claimFields) },
      updateTransforms: [
        ...(!claimDoc ? [{ fieldPath: "createdAt", setToServerValue: "REQUEST_TIME" }] : []),
        { fieldPath: "updatedAt", setToServerValue: "REQUEST_TIME" }
      ],
      currentDocument: { exists: Boolean(claimDoc) }
    });
    if (balanceDoc) {
      writes.push({
        transform: {
          document: balanceName,
          fieldTransforms: [
            { fieldPath: "currentBalance", increment: { integerValue: String(configuredPoints) } },
            { fieldPath: "totalEarned", increment: { integerValue: String(configuredPoints) } },
            { fieldPath: "adsEarned", increment: { integerValue: String(configuredPoints) } },
            { fieldPath: "updatedAt", setToServerValue: "REQUEST_TIME" }
          ]
        },
        currentDocument: { exists: true }
      });
    } else {
      const initial = {
        userId, currentBalance: configuredPoints, totalEarned: configuredPoints,
        adsEarned: configuredPoints, tasksEarned: 0, referralsEarned: 0, totalRedeemed: 0
      };
      writes.push({
        update: { name: balanceName, fields: fields(initial) },
        updateMask: { fieldPaths: Object.keys(initial) },
        updateTransforms: [{ fieldPath: "updatedAt", setToServerValue: "REQUEST_TIME" }],
        currentDocument: { exists: false }
      });
    }
    const ledgerFields = {
      userId, type: "ad_reward", amount: configuredPoints, sourceId: adId,
      description: "مكافأة مشاهدة إعلان: " + String(title || "AdMob").slice(0, 180),
      status: "verified", verificationMethod: "admob_ssv"
    };
    writes.push({
      update: { name: ledgerName, fields: fields(ledgerFields) },
      updateMask: { fieldPaths: Object.keys(ledgerFields) },
      updateTransforms: [{ fieldPath: "createdAt", setToServerValue: "REQUEST_TIME" }],
      currentDocument: { exists: false }
    });
    try {
      await firestoreRequest(":commit", token, {
        method: "POST",
        body: JSON.stringify({ writes, transaction: tx })
      });
      return;
    } catch (error) {
      await firestoreRequest(":rollback", token, { method: "POST", body: JSON.stringify({ transaction: tx }) }).catch(() => {});
      if (attempt === 2) throw error;
    }
  }
}

export default {
  async fetch(request, env) {
    if (request.method !== "GET") return jsonResponse(405, "Method not allowed");
    try {
      const url = new URL(request.url);
      const rawQuery = url.search.startsWith("?") ? url.search.slice(1) : "";
      const params = new URLSearchParams(rawQuery);
      const signature = getParam(params, "signature");
      const keyId = getParam(params, "key_id");
      const userId = getParam(params, "user_id");
      const customData = getParam(params, "custom_data") || "";
      const adUnit = getParam(params, "ad_unit");
      const transactionId = getParam(params, "transaction_id");
      const rewardAmount = Number(getParam(params, "reward_amount"));
      const rewardItem = getParam(params, "reward_item");
      if (!signature || !keyId || !userId || !adUnit || !transactionId || !customData ||
          !Number.isFinite(rewardAmount) || rewardAmount <= 0 || !rewardItem) {
        return jsonResponse(400, "Missing or invalid SSV parameters");
      }
      const keysResponse = await fetch(env.GOOGLE_KEYS_URL || GOOGLE_KEYS_URL);
      if (!keysResponse.ok) throw new Error("Unable to retrieve AdMob verifier keys");
      const keys = await keysResponse.json();
      const key = (keys.keys || []).find((entry) => String(entry.keyId) === String(keyId));
      if (!key?.pem) return jsonResponse(403, "Unknown AdMob key_id");
      if (!await verifySignature(rawQuery, signature, keyId, key.pem)) {
        return jsonResponse(403, "Invalid AdMob SSV signature");
      }
      const parts = customData.split(":");
      if (parts.length !== 3) return jsonResponse(400, "Invalid custom_data");
      const [adId, nonce, claimId] = parts;
      if (!/^[A-Za-z0-9_-]{1,128}$/.test(adId) ||
          !/^[A-Za-z0-9_-]{8,64}$/.test(nonce) ||
          !/^[A-Za-z0-9_-]{1,256}$/.test(claimId) ||
          !/^[A-Za-z0-9_-]{1,128}$/.test(userId) ||
          !/^[A-Za-z0-9_-]{8,128}$/.test(transactionId)) {
        return jsonResponse(400, "Invalid SSV identity values");
      }
      const expectedBase = userId + "_" + adId;
      const dailySuffix = claimId.startsWith(expectedBase + "_") ? claimId.slice(expectedBase.length + 1) : "";
      if (claimId !== expectedBase && !/^\d{8}$/.test(dailySuffix)) {
        return jsonResponse(400, "Claim ID does not match SSV identity");
      }
      const token = await getGoogleAccessToken(env);
      await creditReward(env, token, {
        userId, adId, claimId, nonce, transactionId, adUnit,
        rewardPoints: rewardAmount, title: rewardItem
      });
      return jsonResponse(200, "OK");
    } catch (error) {
      console.error("Simon Wallet AdMob SSV failed", error);
      return jsonResponse(500, "SSV processing failed");
    }
  }
};
