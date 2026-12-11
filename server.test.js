import test from "node:test";
import assert from "node:assert/strict";
import { buildPrompt } from "./server.js";

test("assistant prompt clearly identifies the bot as AI, not the real NUR", () => {
  const prompt = buildPrompt();
  assert.match(prompt, /AI সহকারী/);
  assert.match(prompt, /NUR নামের বাস্তব ব্যক্তি নও/);
});

test("prompt is Bengali-first and adapts to the user's language", () => {
  const prompt = buildPrompt();
  assert.match(prompt, /স্বাভাবিক, সহজ ও বন্ধুসুলভ বাংলায়/);
  assert.match(prompt, /ইংরেজি বা অন্য ভাষায়/);
});

test("prompt protects private information", () => {
  const prompt = buildPrompt();
  assert.match(prompt, /পাসওয়ার্ড/);
  assert.match(prompt, /OTP/);
});

test("prompt asks for concise replies and restrained emoji use", () => {
  const prompt = buildPrompt();
  assert.match(prompt, /ছোট, সরাসরি ও স্বাভাবিক উত্তর/);
  assert.match(prompt, /ইমোজি অল্প/);
});
