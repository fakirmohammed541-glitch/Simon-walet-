/**
 * Simon Wallet - Verified Server-Side Operations (Firebase Cloud Functions v2)
 * Deploy alongside Firestore to automate AdMob SSV verification and balance updates.
 */
const { onRequest } = require("firebase-functions/v2/https");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
const crypto = require("crypto");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-simonwal-fba81c3f-3b65-4324-9cc4-18f138c0af09";
const db = admin.firestore();
db.settings({ databaseId: DATABASE_ID });

/**
 * Verifies Google AdMob Server-Side Verification (SSV) ECDSA callback signatures
 * and atomically credits the user's points balance + verified ledger transaction.
 */
exports.admobSsvCallback = onRequest(async (req, res) => {
  try {
    const query = req.query;
    const signature = query.signature;
    const keyId = query.key_id;
    const userId = query.user_id;
    const customData = query.custom_data || "";

    if (!signature || !keyId || !userId || !customData.includes(":")) {
      res.status(400).send("Missing SSV parameters");
      return;
    }

    // Fetch Google's official AdMob SSV public keys
    const keysResp = await fetch("https://gstatic.com/admob/reward/verifier-keys.json");
    const keysJson = await keysResp.json();
    const keyObj = (keysJson.keys || []).find((k) => String(k.keyId) === String(keyId));
    if (!keyObj) {
      res.status(403).send("Unknown key_id");
      return;
    }

    // Reconstruct raw query payload prior to &signature=
    const fullUrl = req.originalUrl;
    const sigIdx = fullUrl.indexOf("&signature=");
    const queryIdx = fullUrl.indexOf("?");
    if (sigIdx === -1 || queryIdx === -1) {
      res.status(400).send("Invalid query string");
      return;
    }
    const contentToVerify = decodeURIComponent(fullUrl.substring(queryIdx + 1, sigIdx));

    const verifier = crypto.createVerify("SHA256");
    verifier.update(contentToVerify);
    const sigBuf = Buffer.from(signature.replace(/-/g, "+").replace(/_/g, "/"), "base64");
    const isValid = verifier.verify(keyObj.pem, sigBuf);

    if (!isValid) {
      res.status(403).send("Invalid SSV signature");
      return;
    }

    const [adId, nonce] = customData.split(":");
    const claimId = `${userId}_${adId}_${nonce}`;

    await db.runTransaction(async (tx) => {
      const adSnap = await tx.get(db.collection("advertisements").doc(adId));
      if (!adSnap.exists || !adSnap.data().active) {
        throw new Error("Inactive or missing advertisement");
      }
      const rewardPoints = adSnap.data().rewardPoints;
      const claimRef = db.collection("ad_claims").doc(claimId);
      const claimSnap = await tx.get(claimRef);
      if (claimSnap.exists && claimSnap.data().status === "verified") {
        return; // Idempotent guard against duplicate SSV retries
      }

      const balRef = db.collection("points_balances").doc(userId);
      const txRef = db.collection("transactions").doc(`ad_${claimId}`);

      tx.set(
        claimRef,
        {
          userId,
          adId,
          adUnitId: adSnap.data().adUnitId,
          requestedPoints: rewardPoints,
          status: "verified",
          claimNonce: nonce,
          createdAt: claimSnap.exists ? claimSnap.data().createdAt : admin.firestore.FieldValue.serverTimestamp(),
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      tx.set(
        balRef,
        {
          userId,
          currentBalance: admin.firestore.FieldValue.increment(rewardPoints),
          totalEarned: admin.firestore.FieldValue.increment(rewardPoints),
          adsEarned: admin.firestore.FieldValue.increment(rewardPoints),
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        },
        { merge: true }
      );

      tx.set(txRef, {
        userId,
        type: "ad_reward",
        amount: rewardPoints,
        sourceId: adId,
        description: `مكافأة مشاهدة إعلان: ${adSnap.data().title}`,
        status: "verified",
        verificationMethod: "admob_ssv",
        createdAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    });

    res.status(200).send("OK");
  } catch (err) {
    console.error("AdMob SSV error:", err);
    res.status(500).send("SSV verification error");
  }
});
