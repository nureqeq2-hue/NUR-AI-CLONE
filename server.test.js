import test from "node:test";
import assert from "node:assert/strict";
import { buildPrompt } from "./server.js";

test("assistant prompt clearly identifies the bot as AI", () => {
  const prompt = buildPrompt("হ্যালো");
  assert.match(prompt, /AI সহকারী/);
  assert.match(prompt, /NUR নিজে নও/);
});

test("prompt includes the incoming message", () => {
  assert.match(buildPrompt("কেমন আছো?"), /কেমন আছো\?/);
});

test("prompt protects private information", () => {
  const prompt = buildPrompt("test");
  assert.match(prompt, /পাসওয়ার্ড/);
  assert.match(prompt, /OTP/);
});

test("prompt asks for concise replies", () => {
  assert.match(buildPrompt("test"), /১-২ লাইনে/);
});
