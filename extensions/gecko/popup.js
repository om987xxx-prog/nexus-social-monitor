(function () {
  "use strict";

  const ext = typeof browser !== "undefined" ? browser : chrome;
  const isGecko = typeof browser !== "undefined" && navigator.userAgent.toLowerCase().includes("firefox");
  const Guardrails = window.NexusGuardrails;

  const engineBadge = document.getElementById("engineBadge");
  const enabledToggle = document.getElementById("enabledToggle");
  const modeBalanced = document.getElementById("modeBalanced");
  const modeStrict = document.getElementById("modeStrict");
  const statBlocked = document.getElementById("statBlocked");
  const statRewritten = document.getElementById("statRewritten");
  const statPii = document.getElementById("statPii");
  const liveTester = document.getElementById("liveTester");
  const testerResult = document.getElementById("testerResult");
  const apiKeyInput = document.getElementById("apiKeyInput");
  const saveKeyBtn = document.getElementById("saveKeyBtn");
  const keySavedNote = document.getElementById("keySavedNote");
  const resetStatsBtn = document.getElementById("resetStatsBtn");

  if (engineBadge) {
    engineBadge.textContent = isGecko ? "Gecko" : "Chromium";
  }

  let currentStrictness = "balanced";

  function sendMsg(msg) {
    return new Promise((resolve) => {
      try {
        const res = ext.runtime.sendMessage(msg, (resp) => {
          void ext.runtime.lastError;
          resolve(resp || {});
        });
        if (res && typeof res.then === "function") {
          res.then(resolve).catch(() => resolve({}));
        }
      } catch (_) {
        resolve({});
      }
    });
  }

  function setStorage(data) {
    return new Promise((resolve) => {
      try {
        const res = ext.storage.local.set(data, () => resolve());
        if (res && typeof res.then === "function") {
          res.then(resolve).catch(() => resolve());
        }
      } catch (_) {
        resolve();
      }
    });
  }

  function updateStrictnessUi(mode) {
    currentStrictness = mode === "strict" ? "strict" : "balanced";
    modeBalanced.classList.toggle("active", currentStrictness === "balanced");
    modeStrict.classList.toggle("active", currentStrictness === "strict");
    runSandboxCheck();
  }

  function runSandboxCheck() {
    if (!Guardrails) return;
    const analysis = Guardrails.analyzeText(liveTester.value, { strictness: currentStrictness });
    testerResult.className = `tester-result status-${analysis.status.toLowerCase()}`;
    if (analysis.status === "EMPTY") {
      testerResult.textContent = "Type above to see instant blocking & rewrites.";
      return;
    }
    const rewriteHint = analysis.rewrites && analysis.rewrites[0]
      ? ` Calm idea: "${analysis.rewrites[0].text}"`
      : "";
    testerResult.textContent = `[${analysis.badgeText}] ${analysis.explanation}${rewriteHint}`;
  }

  async function init() {
    const s = await sendMsg({ type: "NEXUS_GET_SETTINGS" });
    enabledToggle.checked = s.enabled !== false;
    updateStrictnessUi(s.strictness || "balanced");
    statBlocked.textContent = String(s.statsBlocked || 0);
    statRewritten.textContent = String(s.statsRewritten || 0);
    statPii.textContent = String(s.statsPiiMasked || 0);
    if (s.apiKey) {
      apiKeyInput.value = s.apiKey;
      keySavedNote.textContent = "Custom AI key saved locally (never uploaded elsewhere).";
    }
  }

  enabledToggle.addEventListener("change", () => {
    setStorage({ enabled: enabledToggle.checked });
  });

  modeBalanced.addEventListener("click", () => {
    updateStrictnessUi("balanced");
    setStorage({ strictness: "balanced" });
  });

  modeStrict.addEventListener("click", () => {
    updateStrictnessUi("strict");
    setStorage({ strictness: "strict" });
  });

  liveTester.addEventListener("input", runSandboxCheck);

  saveKeyBtn.addEventListener("click", async () => {
    const val = apiKeyInput.value.trim();
    await setStorage({ apiKey: val });
    keySavedNote.textContent = val
      ? "Key saved locally for custom rewrites."
      : "Cleared key — running 100% offline guardrails.";
  });

  resetStatsBtn.addEventListener("click", async () => {
    await sendMsg({ type: "NEXUS_RESET_STATS" });
    statBlocked.textContent = "0";
    statRewritten.textContent = "0";
    statPii.textContent = "0";
  });

  init();
})();
