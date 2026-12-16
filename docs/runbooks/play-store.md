# Play Store / Trusted Web Activity runbook

1. Install Bubblewrap:
   `npm i -g @bubblewrap/cli`
2. Initialize from the production manifest:
   `bubblewrap init --manifest=https://outreach-iota-ruddy.vercel.app/manifest.json`
3. Build:
   `bubblewrap build`
4. Upload the generated AAB to Google Play Console.
5. Enable Play App Signing.
6. Copy the SHA-256 app signing certificate fingerprint into
   `frontend/public/.well-known/assetlinks.json`.
7. Redeploy the frontend.

Bubblewrap installs a JDK and Android SDK on first run. Back up the signing
keystore and passwords outside the repository. Never commit the keystore.

For a new personal developer account, Google requires a closed test with at
least 12 opted-in testers for 14 continuous days before production access.
Recruit 15–20 testers and avoid minor updates during the testing period.
