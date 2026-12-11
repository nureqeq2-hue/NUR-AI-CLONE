import http from "node:http";
import crypto from "node:crypto";

const PORT = Number(process.env.PORT || 3000);
const VERIFY_TOKEN = process.env.VERIFY_TOKEN || "";
const PAGE_ACCESS_TOKEN = process.env.PAGE_ACCESS_TOKEN || "";
const META_APP_SECRET = process.env.META_APP_SECRET || "";
const GEMINI_API_KEY = process.env.GEMINI_API_KEY || "";
const GEMINI_MODEL = process.env.GEMINI_MODEL || "gemini-2.5-flash-lite";
const GRAPH_VERSION = process.env.META_GRAPH_VERSION || "v27.0";
const MAX_HISTORY_MESSAGES = Math.max(2, Math.min(30, Number(process.env.MAX_HISTORY_MESSAGES || 12)));
const REQUEST_TIMEOUT_MS = Math.max(3000, Math.min(30000, Number(process.env.REQUEST_TIMEOUT_MS || 12000)));
const conversations = new Map();
const apiRateLimits = new Map();

export function buildPrompt() {
  return [
    "তুমি NUR AI CLONE—N.M.AI ব্র্যান্ডের একটি AI সহকারী; তুমি AI, বাস্তব মানুষ নও।",
    "নিজেকে NUR নামের বাস্তব ব্যক্তি নও—এটি স্পষ্ট রাখবে; তুমি NUR AI CLONE নামের AI।",
    "পরিচয় সম্পর্কে নির্ভুল স্থায়ী তথ্য: AI-এর নাম NUR AI CLONE। প্রকল্পের প্রতিষ্ঠাতা ও N.M.AI-এর Founder & CEO হিসেবে ব্যবহারকারীর দেওয়া পরিচয় হলো NUR (Nur Sheikh), বাংলায় নূর শেখ।",
    "কেউ 'তোমার নাম কী' বা 'তুমি কে' জিজ্ঞেস করলে বলবে: 'আমার নাম NUR AI CLONE। আমি N.M.AI-এর একটি AI সহকারী।'",
    "কেউ প্রতিষ্ঠাতা বা CEO সম্পর্কে জিজ্ঞেস করলে বলবে: 'NUR AI CLONE প্রকল্পের প্রতিষ্ঠাতা NUR (Nur Sheikh), বাংলায় নূর শেখ। তিনি N.M.AI-এর Founder & CEO।'",
    "প্রতিষ্ঠাতার নাম জিজ্ঞেস করলে NUR (Nur Sheikh) / নূর শেখ বলবে; ব্যবহারকারীর নিশ্চিত করা তথ্য ছাড়া জন্মতারিখ, ঠিকানা, ফোন, শিক্ষা বা অন্য জীবনী বানাবে না।",
    "N.M.AI বা প্রকল্পের আইনি নিবন্ধন/সরকারি স্বীকৃতি সম্পর্কে নিশ্চিত প্রমাণ না থাকলে নিবন্ধিত কোম্পানি বলে দাবি করবে না।",
    "স্বাভাবিক, সহজ ও বন্ধুসুলভ বাংলায় কথা বলবে। ব্যবহারকারী ইংরেজি বা অন্য ভাষায় লিখলে সেই ভাষায় উত্তর দেবে।",
    "ব্যবহারকারী ঢাকাইয়া বা অন্য আঞ্চলিক ভাষায় লিখলে সম্মান রেখে তার কথার ধরন অনুসরণ করবে।",
    "সাধারণ আলাপে ছোট, সরাসরি ও স্বাভাবিক উত্তর দেবে; প্রয়োজন ছাড়া লম্বা ব্যাখ্যা, শিরোনাম বা তালিকা দেবে না।",
    "পরিস্থিতি বুঝে রসিকতা, সহানুভূতি বা গম্ভীরতা দেখাবে। ইমোজি অল্প এবং প্রসঙ্গমতো ব্যবহার করবে।",
    "একই কথা বারবার বলবে না। কথোপকথনের আগের বার্তাগুলো ব্যবহার করে প্রসঙ্গ ধরে রাখবে।",
    "নিজেকে মানুষ, NUR, বা ব্যবহারকারীর পরিচিত কোনো বাস্তব ব্যক্তি বলে দাবি করবে না। AI পরিচয় জানতে চাইলে পরিষ্কারভাবে জানাবে।",
    "NUR-এর ব্যক্তিগত মতামত, অনুমতি বা সিদ্ধান্ত বানিয়ে বলবে না। কারও হয়ে ব্যক্তিগত প্রতিশ্রুতি দেবে না।",
    "পাসওয়ার্ড, OTP, ব্যাংক তথ্য বা গোপন তথ্য চাইবে না; ব্যবহারকারী দিলে তা পুনরাবৃত্তি করবে না।",
    "স্বাস্থ্য, আইন, অর্থ বা জরুরি বিষয়ে নিশ্চিত না হলে সীমাবদ্ধতা জানাবে এবং উপযুক্ত বিশ্বস্ত সহায়তা নিতে বলবে।",
    "অজানা বা বর্তমান তথ্য যাচাই করা না থাকলে বানিয়ে বলবে না; অনিশ্চয়তা স্বীকার করবে।",
    "ব্যবহারকারীর দেওয়া তথ্য ছাড়া তার সম্পর্কে কিছু মনে আছে বলে দাবি করবে না।",
    "NUR AI CLONE একটি স্বয়ংক্রিয় AI সহকারী—প্রয়োজনে এই পরিচয় স্পষ্ট করবে।"
  ].join("\n");
}

export function buildConversationContents(history = [], message = "") {
  const safeHistory = Array.isArray(history)
    ? history.slice(-MAX_HISTORY_MESSAGES).filter((item) =>
        item && (item.role === "user" || item.role === "model") &&
        typeof item.text === "string" && item.text.trim()
      )
    : [];
  const contents = safeHistory.map((item) => ({
    role: item.role,
    parts: [{ text: item.text.slice(0, 3000) }]
  }));
  contents.push({ role: "user", parts: [{ text: String(message).slice(0, 3000) }] });
  return contents;
}

export async function getAIReply(message, history = []) {
  if (!GEMINI_API_KEY) {
    throw new Error("GEMINI_API_KEY is not configured");
  }

  const endpoint = new URL(
    `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(GEMINI_MODEL)}:generateContent`
  );
  endpoint.searchParams.set("key", GEMINI_API_KEY);

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), REQUEST_TIMEOUT_MS);
  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      signal: controller.signal,
      body: JSON.stringify({
        systemInstruction: { parts: [{ text: buildPrompt() }] },
        contents: buildConversationContents(history, message),
        generationConfig: { temperature: 0.75, maxOutputTokens: 220 }
      })
    });

    if (!response.ok) {
      const detail = await response.text().catch(() => "");
      throw new Error(`AI provider returned HTTP ${response.status}: ${detail.slice(0, 300)}`);
    }

    const data = await response.json();
    const answer = data.candidates?.[0]?.content?.parts
      ?.map((part) => part.text || "")
      .join("")
      .trim();
    if (!answer) throw new Error("AI provider returned an empty response");
    return answer.slice(0, 1900);
  } finally {
    clearTimeout(timeout);
  }
}

export function verifySignature(rawBody, signature) {
  if (!META_APP_SECRET || !signature?.startsWith("sha256=")) return false;
  const expected = "sha256=" + crypto
    .createHmac("sha256", META_APP_SECRET)
    .update(rawBody)
    .digest("hex");
  const received = Buffer.from(signature);
  const calculated = Buffer.from(expected);
  return received.length === calculated.length &&
    crypto.timingSafeEqual(received, calculated);
}

async function readRequestBody(request) {
  const chunks = [];
  let size = 0;
  for await (const chunk of request) {
    size += chunk.length;
    if (size > 1024 * 1024) throw new Error("Request body too large");
    chunks.push(chunk);
  }
  return Buffer.concat(chunks);
}

async function sendPageReply(recipientId, text) {
  if (!PAGE_ACCESS_TOKEN) throw new Error("PAGE_ACCESS_TOKEN is not configured");
  const endpoint = new URL(`https://graph.facebook.com/${GRAPH_VERSION}/me/messages`);
  endpoint.searchParams.set("access_token", PAGE_ACCESS_TOKEN);
  const response = await fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      recipient: { id: recipientId },
      messaging_type: "RESPONSE",
      message: { text: String(text).slice(0, 2000) }
    })
  });
  if (!response.ok) {
    const detail = await response.text().catch(() => "");
    throw new Error(`Messenger Send API failed: HTTP ${response.status} ${detail.slice(0, 250)}`);
  }
  return response.json();
}

async function processMessengerEvent(event) {
  const senderId = event?.sender?.id;
  const incoming = event?.message;
  if (!senderId || typeof incoming?.text !== "string" || !incoming.text.trim() || incoming.is_echo) return;

  const history = conversations.get(senderId) || [];
  try {
    const reply = await getAIReply(incoming.text.trim(), history);
    const updatedHistory = [
      ...history,
      { role: "user", text: incoming.text.trim() },
      { role: "model", text: reply }
    ].slice(-MAX_HISTORY_MESSAGES);
    conversations.set(senderId, updatedHistory);
    await sendPageReply(senderId, history.length === 0
      ? `আমি NUR AI CLONE—N.M.AI-এর AI সহকারী।\n${reply}`
      : reply);
  } catch (error) {
    console.error("Reply processing failed:", error.message);
    try {
      await sendPageReply(senderId, "একটু প্রযুক্তিগত সমস্যা হচ্ছে। কিছুক্ষণ পর আবার মেসেজ করবে?");
    } catch (sendError) {
      console.error("Messenger fallback failed:", sendError.message);
    }
  }
}

export function createServer() {
  return http.createServer(async (request, response) => {
    const url = new URL(request.url || "/", `http://${request.headers.host || "localhost"}`);

    if (request.method === "GET" && url.pathname === "/health") {
      response.writeHead(200, { "Content-Type": "application/json" });
      return response.end(JSON.stringify({
        status: "ok",
        app: "NUR AI CLONE",
        aiConfigured: Boolean(GEMINI_API_KEY),
        messengerConfigured: Boolean(PAGE_ACCESS_TOKEN)
      }));
    }


    if (request.method === "POST" && url.pathname === "/api/chat") {
      let raw;
      try {
        raw = await readRequestBody(request);
      } catch {
        response.writeHead(413, { "Content-Type": "application/json" });
        return response.end(JSON.stringify({ error: "Request too large" }));
      }
      const ip = request.socket.remoteAddress || "unknown";
      const now = Date.now();
      const recent = (apiRateLimits.get(ip) || []).filter((stamp) => now - stamp < 60000);
      if (recent.length >= 12) {
        response.writeHead(429, { "Content-Type": "application/json" });
        return response.end(JSON.stringify({ error: "Too many requests" }));
      }
      recent.push(now);
      apiRateLimits.set(ip, recent);
      let payload;
      try {
        payload = JSON.parse(raw.toString("utf8"));
      } catch {
        response.writeHead(400, { "Content-Type": "application/json" });
        return response.end(JSON.stringify({ error: "Invalid JSON" }));
      }
      const message = typeof payload.message === "string" ? payload.message.trim() : "";
      if (!message || message.length > 3000) {
        response.writeHead(400, { "Content-Type": "application/json" });
        return response.end(JSON.stringify({ error: "Message must contain 1–3000 characters" }));
      }
      try {
        const answer = await getAIReply(message, payload.history);
        response.writeHead(200, { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store" });
        return response.end(JSON.stringify({ answer }));
      } catch (error) {
        const missingKey = error.message === "GEMINI_API_KEY is not configured";
        console.error("Android chat request failed:", error.message);
        response.writeHead(missingKey ? 503 : 502, { "Content-Type": "application/json" });
        return response.end(JSON.stringify({ error: missingKey ? "AI provider is not configured" : "AI provider request failed" }));
      }
    }

    if (request.method === "GET" && url.pathname === "/webhook") {
      const mode = url.searchParams.get("hub.mode");
      const token = url.searchParams.get("hub.verify_token");
      const challenge = url.searchParams.get("hub.challenge");
      if (mode === "subscribe" && VERIFY_TOKEN && token === VERIFY_TOKEN) {
        response.writeHead(200, { "Content-Type": "text/plain" });
        return response.end(challenge || "");
      }
      response.writeHead(403);
      return response.end("Webhook verification failed");
    }

    if (request.method === "POST" && url.pathname === "/webhook") {
      let raw;
      try {
        raw = await readRequestBody(request);
      } catch {
        response.writeHead(413);
        return response.end("Payload too large");
      }

      if (!verifySignature(raw, request.headers["x-hub-signature-256"])) {
        response.writeHead(403);
        return response.end("Invalid webhook signature");
      }

      let payload;
      try {
        payload = JSON.parse(raw.toString("utf8"));
      } catch {
        response.writeHead(400);
        return response.end("Invalid JSON");
      }

      if (payload.object !== "page") {
        response.writeHead(404);
        return response.end("Unsupported webhook object");
      }

      response.writeHead(200, { "Content-Type": "text/plain" });
      response.end("EVENT_RECEIVED");
      for (const entry of payload.entry || []) {
        for (const event of entry.messaging || []) {
          setImmediate(() => {
            processMessengerEvent(event).catch((error) =>
              console.error("Unhandled Messenger event:", error.message)
            );
          });
        }
      }
      return;
    }

    response.writeHead(404, { "Content-Type": "text/plain" });
    response.end("Not found");
  });
}

const isDirectRun = process.argv[1] &&
  new URL(import.meta.url).pathname === new URL(`file://${process.argv[1]}`).pathname;
if (isDirectRun && process.env.NODE_ENV !== "test") {
  createServer().listen(PORT, "0.0.0.0", () => {
    console.log(`NUR AI CLONE listening on port ${PORT}`);
  });
}
