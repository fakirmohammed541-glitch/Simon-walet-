/**
 * Simon Wallet - AdMob Server-Side Verification (Firebase Cloud Functions v2).
 * Only a verified AdMob SSV callback can credit points.
 */
const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const crypto = require("crypto");

const app = admin.initializeApp();
const DATABASE_ID = "ai-studio-android-simonwal-fba81c3f-3b65-4324-9cc4-18f138c0af09";
const db = getFirestore(app, DATABASE_ID);
const GOOGLE_KEYS_URL = "https://gstatic.com/admob/reward/verifier-keys.json";

function getRawQuery(req) {
  const requestUrl = req.originalUrl || req.url || "";
  const questionMark = requestUrl.indexOf("?");
  return questionMark >= 0 ? requestUrl.slice(questionMark + 1) : "";
}

function verifyAdMobSignature(rawQuery, signature, keyId, publicKeyPem) {
  const signatureMarker = "&signature=";
  const signatureIndex = rawQuery.indexOf(signatureMarker);
  if (signatureIndex < 0 || !rawQuery.endsWith("&key_id=" + keyId)) {
    return false;
  }

  // Google requires the original, unmodified query-string order and bytes.
  const signedPayload = rawQuery.slice(0, signatureIndex);
  const verifier = crypto.createVerify("SHA256");
  verifier.update(signedPayload, "utf8");
  verifier.end();

  const signatureBytes = Buffer.from(
    signature.replace(/-/g, "+").replace(/_/g, "/"),
    "base64"
  );
  return verifier.verify(publicKeyPem, signatureBytes);
}

exports.admobSsvCallback = onRequest(
  { region: "us-central1", maxInstances: 5 },
  async (req, res) => {
    try {
      if (req.method !== "GET") {
        res.status(405).send("Method not allowed");
        return;
      }

      const rawQuery = getRawQuery(req);
      const params = new URLSearchParams(rawQuery);
      const signature = params.get("signature");
      const keyId = params.get("key_id");
      const userId = params.get("user_id");
      const customData = params.get("custom_data") || "";
      const adUnitFromCallback = params.get("ad_unit");
      const transactionId = params.get("transaction_id");
      const rewardAmount = Number(params.get("reward_amount"));
      const rewardItem = params.get("reward_item");

      if (
        !signature || !keyId || !userId || !adUnitFromCallback ||
        !transactionId || !customData || !Number.isFinite(rewardAmount) ||
        rewardAmount <= 0 || !rewardItem
      ) {
        res.status(400).send("Missing or invalid SSV parameters");
        return;
      }

      const keysResponse = await fetch(GOOGLE_KEYS_URL, {
        signal: AbortSignal.timeout(10000),
      });
      if (!keysResponse.ok) {
        throw new Error("Unable to retrieve AdMob verifier keys");
      }
      const keysJson = await keysResponse.json();
      const publicKey = (keysJson.keys || []).find(
        (key) => String(key.keyId) === String(keyId)
      );
      if (!publicKey || !publicKey.pem) {
        res.status(403).send("Unknown AdMob key_id");
        return;
      }

      if (!verifyAdMobSignature(rawQuery, signature, keyId, publicKey.pem)) {
        res.status(403).send("Invalid AdMob SSV signature");
        return;
      }

      const customParts = customData.split(":");
      if (customParts.length !== 3) {
        res.status(400).send("Invalid custom_data");
        return;
      }
      const [adId, nonce, claimId] = customParts;
      if (
        !adId || !/^[A-Za-z0-9_-]{1,128}$/.test(adId) ||
        !nonce || !/^[A-Za-z0-9_-]{8,64}$/.test(nonce) ||
        !claimId || !/^[A-Za-z0-9_-]{1,256}$/.test(claimId) ||
        !/^[A-Za-z0-9_-]{1,128}$/.test(userId) ||
        !/^[A-Za-z0-9_-]{8,128}$/.test(transactionId)
      ) {
        res.status(400).send("Invalid SSV identity values");
        return;
      }

      const expectedClaimBase = userId + "_" + adId;
      const dailySuffix = claimId.startsWith(expectedClaimBase + "_")
        ? claimId.slice(expectedClaimBase.length + 1)
        : "";
      const isDailyClaim = /^\d{8}$/.test(dailySuffix);
      const isSingleClaim = claimId === expectedClaimBase;
      if (!isDailyClaim && !isSingleClaim) {
        res.status(400).send("Claim ID does not match the SSV user and placement");
        return;
      }

      const adRef = db.collection("advertisements").doc(adId);
      const claimRef = db.collection("ad_claims").doc(claimId);
      const balanceRef = db.collection("points_balances").doc(userId);
      const ledgerRef = db.collection("transactions").doc("admob_" + transactionId);

      await db.runTransaction(async (transaction) => {
        const adSnapshot = await transaction.get(adRef);
        const claimSnapshot = await transaction.get(claimRef);
        const ledgerSnapshot = await transaction.get(ledgerRef);
        const balanceSnapshot = await transaction.get(balanceRef);

        if (ledgerSnapshot.exists || (claimSnapshot.exists && claimSnapshot.get("status") === "verified")) {
          return; // Idempotent: AdMob may retry the same callback.
        }

        if (!adSnapshot.exists || adSnapshot.get("active") !== true) {
          throw new Error("Advertisement is inactive or missing");
        }

        const ad = adSnapshot.data();
        const configuredAdUnit = String(ad.adUnitId || "").trim();
        const configuredUnitSuffix = configuredAdUnit.split("/").pop();
        if (
          adUnitFromCallback !== configuredAdUnit &&
          adUnitFromCallback !== configuredUnitSuffix
        ) {
          throw new Error("SSV ad_unit does not match the configured placement");
        }

        if (ad.oneTimePerDay === true && !isDailyClaim) {
          throw new Error("Daily advertisement requires a daily claim ID");
        }
        if (ad.oneTimePerDay !== true && !isSingleClaim) {
          throw new Error("Non-daily advertisement requires a single claim ID");
        }

        if (claimSnapshot.exists) {
          const existingClaim = claimSnapshot.data();
          if (
            existingClaim.userId !== userId ||
            existingClaim.adId !== adId ||
            existingClaim.claimNonce !== nonce ||
            existingClaim.adUnitId !== configuredAdUnit ||
            existingClaim.status !== "pending_verification"
          ) {
            throw new Error("Existing ad claim does not match this SSV callback");
          }
        }

        const rewardPoints = Number(ad.rewardPoints);
        if (!Number.isSafeInteger(rewardPoints) || rewardPoints <= 0 || rewardPoints > 50000) {
          throw new Error("Invalid configured reward points");
        }

        transaction.set(
          claimRef,
          {
            userId,
            adId,
            adUnitId: configuredAdUnit,
            requestedPoints: rewardPoints,
            status: "verified",
            claimNonce: nonce,
            createdAt: claimSnapshot.exists && claimSnapshot.get("createdAt")
              ? claimSnapshot.get("createdAt")
              : FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );

        if (balanceSnapshot.exists) {
          transaction.update(balanceRef, {
            currentBalance: FieldValue.increment(rewardPoints),
            totalEarned: FieldValue.increment(rewardPoints),
            adsEarned: FieldValue.increment(rewardPoints),
            updatedAt: FieldValue.serverTimestamp(),
          });
        } else {
          transaction.create(balanceRef, {
            userId,
            currentBalance: rewardPoints,
            totalEarned: rewardPoints,
            adsEarned: rewardPoints,
            tasksEarned: 0,
            referralsEarned: 0,
            totalRedeemed: 0,
            updatedAt: FieldValue.serverTimestamp(),
          });
        }

        transaction.create(ledgerRef, {
          userId,
          type: "ad_reward",
          amount: rewardPoints,
          sourceId: adId,
          description: "مكافأة مشاهدة إعلان: " + String(ad.title || "AdMob").slice(0, 180),
          status: "verified",
          verificationMethod: "admob_ssv",
          createdAt: FieldValue.serverTimestamp(),
        });
      });

      res.status(200).send("OK");
    } catch (error) {
      console.error("AdMob SSV callback failed:", error);
      res.status(500).send("SSV processing failed");
    }
  }
);
