# Alarm Task backend (Cloudflare Worker, free plan is enough to start)

1. Install Node.js, then in this folder: `npx wrangler login`
2. Add secrets (each command asks for the value):
   - `npx wrangler secret put APP_TOKEN`         (make up a long random string)
   - `npx wrangler secret put ANTHROPIC_API_KEY` (from console.anthropic.com; AI usage is billed to you per check)
   - `npx wrangler secret put BREVO_API_KEY`     (free account at brevo.com)
   - `npx wrangler secret put SENDER_EMAIL`      (an email address you verified as a sender in Brevo)
3. `npx wrangler deploy` prints your URL, e.g. https://alarm-task-api.yourname.workers.dev
4. In GitHub: Settings > Secrets and variables > Actions:
   - Variables tab: `VERIFY_API_URL` = that URL (no trailing slash)
   - Secrets tab: `APP_TOKEN` = the same token as in step 2
5. Push to rebuild the app.

Notes
- The AI model is read from the optional variable `MODEL` (default `claude-haiku-5-5`). Check the current model names and prices in Anthropic's docs.
- The app token is inside the APK, so a determined person can extract it. Before a big launch add rate limiting
  (Cloudflare rate-limit rules) and Play Integrity, and set a spending limit on your AI account.
