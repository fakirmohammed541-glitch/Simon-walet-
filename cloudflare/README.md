# Simon Wallet — Cloudflare AdMob SSV bridge

This is a separate migration candidate. It does not replace or disable the existing Firebase Cloud Function.

## Required secret

Create a Cloudflare Worker secret named `GCP_SERVICE_ACCOUNT_JSON` containing the complete service-account JSON for project `gen-lang-client-0653998105`. The service account must have the minimum Firestore permissions needed to read and update the configured Firestore database. Do not paste the JSON or private key into GitHub, chat, or source files.

Optional Worker variables:
- `FIRESTORE_DATABASE_ID` is currently fixed in the source to the app's named database.
- `GOOGLE_KEYS_URL` can override the AdMob verifier-key URL.

## Important validation before production

1. Deploy only to a test Worker URL first.
2. Configure AdMob SSV callback URL to the Worker test URL only after reviewing the implementation and service-account permissions.
3. Verify a real test ad callback and inspect Firestore documents: `ad_claims`, `points_balances`, and `transactions`.
4. Confirm duplicate callback retries do not credit points twice.
5. Keep the Firebase function deployed until the Worker has passed end-to-end tests. Do not point production AdMob traffic at an untested Worker.

The Worker verifies the original query string using AdMob's ECDSA/SHA-256 public key, checks the signed user/placement/claim/nonce, requires the app-created `pending_verification` claim to already exist, checks the configured ad and ad-unit in Firestore, and uses a Firestore transaction with a create-only ledger document to make credits idempotent.

This is an initial migration candidate and must be tested against real AdMob callback samples and Firestore REST behavior before production use.
