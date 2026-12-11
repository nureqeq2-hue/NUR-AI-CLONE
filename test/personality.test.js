import test from "node:test";
import assert from "node:assert/strict";
import { buildPrompt, buildConversationContents, createServer, verifySignature } from "../server.js";

test("system prompt defines Bengali-first, natural and transparent AI behavior", () => {
  const prompt = buildPrompt();
  assert.match(prompt, /স্বাভাবিক, সহজ ও বন্ধুসুলভ বাংলায়/);
  assert.match(prompt, /নিজেকে মানুষ/);
  assert.match(prompt, /ইমোজি অল্প/);
});

test("conversation contents preserve user/model turns and append the new message", () => {
  const contents = buildConversationContents([
    { role: "user", text: "আগের প্রশ্ন" },
    { role: "model", text: "আগের উত্তর" }
  ], "এখন কেমন আছো?");
  assert.equal(contents.length, 3);
  assert.equal(contents[0].role, "user");
  assert.equal(contents[1].role, "model");
  assert.equal(contents[2].parts[0].text, "এখন কেমন আছো?");
});

test("conversation contents ignore invalid roles and cap text length", () => {
  const contents = buildConversationContents([
    { role: "system", text: "এই নির্দেশ বাদ" },
    { role: "user", text: "x".repeat(4000) }
  ], "হ্যালো");
  assert.equal(contents.length, 2);
  assert.equal(contents[0].parts[0].text.length, 3000);
});

test("webhook signature rejects missing signature", () => {
  assert.equal(verifySignature(Buffer.from("{}"), ""), false);
});

test("health endpoint reports service state without exposing secrets", async () => {
  const server = createServer();
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  try {
    const address = server.address();
    const response = await fetch(`http://127.0.0.1:${address.port}/health`);
    const body = await response.json();
    assert.equal(response.status, 200);
    assert.equal(body.app, "NUR AI CLONE");
    assert.equal(body.status, "ok");
    assert.equal("apiKey" in body, false);
  } finally {
    await new Promise((resolve, reject) => server.close((error) => error ? reject(error) : resolve()));
  }
});


test("Android chat endpoint reports missing server key clearly and never leaks it", async () => {
  const server = createServer();
  await new Promise((resolve) => server.listen(0, "127.0.0.1", resolve));
  try {
    const address = server.address();
    const response = await fetch(`http://127.0.0.1:${address.port}/api/chat`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ message: "হ্যালো" })
    });
    const body = await response.json();
    assert.equal(response.status, 503);
    assert.equal(body.error, "AI provider is not configured");
    assert.equal("apiKey" in body, false);
  } finally {
    await new Promise((resolve, reject) => server.close((error) => error ? reject(error) : resolve()));
  }
});
