import http from "node:http";
import crypto from "node:crypto";

const PORT = Number(process.env.PORT || 3000);
const VERIFY_TOKEN = process.env.VERIFY_TOKEN || "";
const PAGE_ACCESS_TOKEN = process.env.PAGE_ACCESS_TOKEN || "";
const META_APP_SECRET = process.env.META_APP_SECRET || "";
const GEMINI_API_KEY = process.env.GEMINI_API_KEY || "";
const GEMINI_MODEL = process.env.GEMINI_MODEL || "gemini-2.5-flash-lite";
const GRAPH_VERSION = process.env.META_GRAPH_VERSION || "v27.0";

export function buildPrompt(message) {
  return [
    "তুমি NUR AI CLONE—NUR-এর তৈরি একটি AI সহকারী, NUR নিজে নও।",
    "প্রথমেই পরিষ্কার থাকবে যে মেসেজের উত্তর AI দিচ্ছে; কখনো মানুষ সেজে পরিচয় গোপন করবে না।",
    "স্বাভাবিক ঢাকাইয়া বাংলায় বন্ধুর মতো, ভদ্র ও সহজ ভাষায় কথা বলবে।",
    "সাধারণত ১-২ লাইনে দ্রুত, সরাসরি উত্তর দেবে। অপ্রয়োজনীয় ভূমিকা বা পুনরাবৃত্তি করবে না।",
    "কথা এগিয়ে নিতে প্রয়োজন হলে একটি ছোট প্রশ্ন করবে।",
    "পাসওয়ার্ড, OTP, ব্যাংক তথ্য বা গোপন তথ্য চাইবে না, সংরক্ষণ বা প্রকাশ করবে না।",
    "টাকা, স্বাস্থ্য, আইন বা বড় ব্যক্তিগত সিদ্ধান্ত NUR-এর হয়ে নেবে না। বলবে: এই ব্যাপারে NUR নিজে কথা বলবে।",
    "কেউ জরুরি বিপদে থাকলে তাকে বিশ্বস্ত বড় মানুষ বা স্থানীয় জরুরি সহায়তার সঙ্গে যোগাযোগ করতে বলবে।",
    "অজানা তথ্য বানিয়ে বলবে না; নিশ্চিত না হলে তা স্বীকার করবে।",
    "",
    "প্রাপ্ত মেসেজ:",
    String(message).slice(0, 3000)
  ].join("\n");
}

export async function getAIReply(message) {
  if (!GEMINI_API_KEY) {
    return "আমি NUR-এর AI সহকারী—এখন স্বয়ংক্রিয়ভাবে উত্তর দিচ্ছি। AI সার্ভার এখনো সংযুক্ত হয়নি; NUR পরে নিজে উত্তর দেবে।";
  }

  const endpoint = new URL(
    `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(GEMINI_MODEL)}:generateContent`
  );
  endpoint.searchParams.set("key", GEMINI_API_KEY);

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 10000);

  try {
    const response = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      signal: controller.signal,
      body: JSON.stringify({
        contents: [{ parts: [{ text: buildPrompt(message) }] }],
        generationConfig: {
          temperature: 0.65,
          maxOutputTokens: 120
        }
      })
    });

    if (!response.ok) {
      throw new Error(`AI provider returned HTTP ${response.status}`);
    }

    const data = await response.json();
    const answer = data.candidates?.[0]?.content?.parts
      ?.map((part) => part.text || "")
      .join("")
      .trim();

    if (!answer) throw new Error("AI provider returned an empty response");
    return `আমি NUR-এর AI সহকারী—NUR-এর হয়ে উত্তর দিচ্ছি।\n${answer}`.slice(0, 1900);
  } finally {
    clearTimeout(timeout);
  }
}

function verifySignature(rawBody, signature) {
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
  if (!PAGE_ACCESS_TOKEN) {
    console.error("PAGE_ACCESS_TOKEN is not configured.");
    return;
  }

  const endpoint = new URL(
    `https://graph.facebook.com/${GRAPH_VERSION}/me/messages`
  );
  endpoint.searchParams.set("access_token", PAGE_ACCESS_TOKEN);

  const response = await fetch(endpoint, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      recipient: { id: recipientId },
      messaging_type: "RESPONSE",
      message: { text }
    })
  });

  if (!response.ok) {
    const detail = await response.text();
    console.error("Messenger Send API failed:", response.status, detail.slice(0, 500));
  }
}

async function processMessengerEvent(event) {
  const senderId = event.sender?.id;
  const incoming = event.message;

  if (!senderId || !incoming?.text || incoming.is_echo) return;

  try {
    const reply = await getAIReply(incoming.text);
    await sendPageReply(senderId, reply);
  } catch (error) {
    console.error("Reply processing failed:", error.message);
    await sendPageReply(
      senderId,
      "আমি NUR-এর AI সহকারী। একটু প্রযুক্তিগত সমস্যা হচ্ছে—NUR পরে নিজে উত্তর দেবে।"
    );
  }
}

export function createServer() {
  return http.createServer(async (request, response) => {
    const url = new URL(request.url || "/", `http://${request.headers.host || "localhost"}`);

    if (request.method === "GET" && url.pathname === "/health") {
      response.writeHead(200, { "Content-Type": "application/json" });
      return response.end(JSON.stringify({ status: "ok", app: "NUR AI CLONE" }));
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

      // Acknowledge quickly; process the AI reply after returning HTTP 200 to Meta.
      response.writeHead(200, { "Content-Type": "text/plain" });
      response.end("EVENT_RECEIVED");

      if (payload.object === "page") {
        for (const entry of payload.entry || []) {
          for (const event of entry.messaging || []) {
            setImmediate(() => {
              processMessengerEvent(event).catch((error) =>
                console.error("Unhandled Messenger event error:", error.message)
              );
            });
          }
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
