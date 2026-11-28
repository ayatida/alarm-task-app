// Alarm Task backend: keeps your AI and email keys off the phone.
// POST /verify  {task, references:[base64 jpeg], frames:[base64 jpeg]} -> {performed, confidence, reason}
// POST /notify  {to_email, to_name, subject, message}                    -> {ok:true}
// Secrets: APP_TOKEN, ANTHROPIC_API_KEY, BREVO_API_KEY, SENDER_EMAIL. Optional var: MODEL

const SYSTEM = `You check, from camera frames, whether a person is performing a task right now.
Reference images show what the task looks like. The live frames are oldest to newest.
Be strict. Answer performed=true only if the live person is clearly doing the task in these frames.
If the frames show a screen, a printed photo or a video of someone doing it, answer performed=false.
Reply with ONLY a JSON object: {"performed": true|false, "confidence": 0..1, "reason": "max 12 words"}`;

const json = (obj, status = 200) =>
  new Response(JSON.stringify(obj), { status, headers: { "content-type": "application/json" } });

export default {
  async fetch(req, env) {
    if (req.method !== "POST") return json({ error: "method not allowed" }, 405);
    if (!env.APP_TOKEN || req.headers.get("X-App-Token") !== env.APP_TOKEN) return json({ error: "unauthorized" }, 401);
    let body;
    try { body = await req.json(); } catch { return json({ error: "bad json" }, 400); }
    const path = new URL(req.url).pathname;
    if (path === "/verify") return verify(body, env);
    if (path === "/notify") return notify(body, env);
    return json({ error: "not found" }, 404);
  },
};

async function verify(body, env) {
  const task = String(body.task || "").slice(0, 200);
  const refs = Array.isArray(body.references) ? body.references.slice(0, 3) : [];
  const frames = Array.isArray(body.frames) ? body.frames.slice(0, 3) : [];
  if (!task || frames.length === 0) return json({ error: "task and frames required" }, 400);
  if ([...refs, ...frames].some((b) => typeof b !== "string" || b.length > 600000)) return json({ error: "image too large" }, 413);

  const img = (data) => ({ type: "image", source: { type: "base64", media_type: "image/jpeg", data } });
  const content = [{ type: "text", text: `Task the person must perform: "${task}"` }];
  if (refs.length) { content.push({ type: "text", text: "Reference examples of the task:" }, ...refs.map(img)); }
  content.push({ type: "text", text: "Live camera frames, oldest to newest:" }, ...frames.map(img));
  content.push({ type: "text", text: "Is the live person performing the task? Reply with the JSON only." });

  const r = await fetch("https://api.anthropic.com/v1/messages", {
    method: "POST",
    headers: { "x-api-key": env.ANTHROPIC_API_KEY, "anthropic-version": "2023-06-01", "content-type": "application/json" },
    body: JSON.stringify({ model: env.MODEL || "claude-haiku-5-5", max_tokens: 200, system: SYSTEM, messages: [{ role: "user", content }] }),
  });
  if (!r.ok) return json({ error: "model error", status: r.status }, 502);
  const data = await r.json();
  const text = (data.content || []).find((c) => c.type === "text")?.text || "";
  const m = text.match(/\{[\s\S]*\}/);
  if (!m) return json({ error: "bad model output" }, 502);
  try {
    const p = JSON.parse(m[0]);
    const confidence = Math.max(0, Math.min(1, Number(p.confidence) || 0));
    return json({ performed: p.performed === true, confidence, reason: String(p.reason || "").slice(0, 140) });
  } catch {
    return json({ error: "bad model output" }, 502);
  }
}

async function notify(body, env) {
  const email = String(body.to_email || "");
  if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(email)) return json({ error: "bad email" }, 400);
  const message = String(body.message || "").slice(0, 500);
  if (!message) return json({ error: "message required" }, 400);
  const r = await fetch("https://api.brevo.com/v3/smtp/email", {
    method: "POST",
    headers: { "api-key": env.BREVO_API_KEY, "content-type": "application/json", accept: "application/json" },
    body: JSON.stringify({
      sender: { name: "Alarm Task", email: env.SENDER_EMAIL },
      to: [{ email, name: String(body.to_name || "") || undefined }],
      subject: String(body.subject || "Alarm Task update").slice(0, 100),
      textContent: message,
    }),
  });
  return r.ok ? json({ ok: true }) : json({ error: "email failed", status: r.status }, 502);
}
