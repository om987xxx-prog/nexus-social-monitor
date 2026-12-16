(function () {
  "use strict";

  const Guardrails = window.NexusGuardrails;
  if (!Guardrails) return;

  const composer = document.getElementById("demoComposer");
  const strictToggle = document.getElementById("demoStrictToggle");
  const badge = document.getElementById("demoBadge");
  const badgeText = document.getElementById("demoBadgeText");
  const statusHint = document.getElementById("demoStatusHint");
  const postBtn = document.getElementById("demoPostBtn");
  const postedLog = document.getElementById("demoPostedLog");

  const popTitle = document.getElementById("demoPopTitle");
  const popDesc = document.getElementById("demoPopDesc");
  const flagChips = document.getElementById("demoFlagChips");
  const piiAction = document.getElementById("demoPiiAction");
  const rewritesWrap = document.getElementById("demoRewrites");
  const crisisPanel = document.getElementById("demoCrisisHelplines");

  function clearChildren(el) {
    while (el.firstChild) el.removeChild(el.firstChild);
  }

  function evaluate() {
    const strictness = strictToggle && strictToggle.checked ? "strict" : "balanced";
    const res = Guardrails.analyzeText(composer.value, { strictness });

    badge.className = `inline-shield status-${res.status.toLowerCase()}`;
    badgeText.textContent = res.badgeText;

    popTitle.textContent = res.title;
    popDesc.textContent = res.explanation;

    clearChildren(flagChips);
    (res.flaggedPhrases || []).forEach((phrase) => {
      const chip = document.createElement("span");
      chip.className = "flag-chip";
      chip.textContent = `"${phrase}"`;
      flagChips.appendChild(chip);
    });

    clearChildren(piiAction);
    if (res.pii && res.pii.hasPii) {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "mask-choice";
      btn.textContent = `Mask Personal Info (${res.pii.categories.join(", ")}) in 1 Click`;
      btn.addEventListener("click", () => {
        composer.value = res.pii.maskedText;
        postedLog.hidden = true;
        evaluate();
      });
      piiAction.appendChild(btn);
    }

    clearChildren(rewritesWrap);
    (res.rewrites || []).forEach((opt) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "rewrite-choice";
      const s = document.createElement("strong");
      s.textContent = opt.style;
      const t = document.createElement("span");
      t.textContent = opt.text;
      btn.appendChild(s);
      btn.appendChild(t);
      btn.addEventListener("click", () => {
        composer.value = opt.text;
        postedLog.hidden = true;
        evaluate();
      });
      rewritesWrap.appendChild(btn);
    });

    clearChildren(crisisPanel);
    if (res.status === "CRISIS") {
      crisisPanel.hidden = false;
      const heading = document.createElement("strong");
      heading.textContent = "Immediate Support & Helplines:";
      crisisPanel.appendChild(heading);
      res.helplines.forEach((h) => {
        const div = document.createElement("div");
        div.textContent = `${h.number} — ${h.name} (${h.note})`;
        crisisPanel.appendChild(div);
      });
    } else {
      crisisPanel.hidden = true;
    }

    if (res.shouldBlock) {
      statusHint.textContent = "Blocked: Edit or click a calm rewrite before posting.";
      postBtn.textContent = "Post Blocked";
    } else {
      statusHint.textContent = res.pii && res.pii.hasPii
        ? "Privacy caution: consider masking phone/email/OTP before posting."
        : "Grammarly-style live tone guard is active.";
      postBtn.textContent = "Post Comment";
    }

    return res;
  }

  function tryPost(e) {
    if (e) e.preventDefault();
    const res = evaluate();
    const text = composer.value.trim();
    if (!text) {
      postedLog.hidden = false;
      postedLog.className = "posted-banner is-blocked";
      postedLog.textContent = "Type a message first or pick one of the preset scenarios above.";
      return;
    }
    if (res.shouldBlock) {
      postedLog.hidden = false;
      postedLog.className = "posted-banner is-blocked";
      postedLog.textContent = `Blocked by NEXUS Guard! "${res.badgeText}" stopped this from posting. Pick a calmer rewrite on the right.`;
      return;
    }
    postedLog.hidden = false;
    postedLog.className = "posted-banner is-sent";
    postedLog.textContent = `Posted safely: "${text}"`;
  }

  document.querySelectorAll(".preset-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      composer.value = btn.getAttribute("data-text") || "";
      postedLog.hidden = true;
      evaluate();
    });
  });

  composer.addEventListener("input", () => {
    postedLog.hidden = true;
    evaluate();
  });

  composer.addEventListener("keydown", (e) => {
    if (e.key === "Enter" && !e.shiftKey) {
      tryPost(e);
    }
  });

  strictToggle.addEventListener("change", evaluate);
  postBtn.addEventListener("click", tryPost);

  // Preload first example so visitors immediately see the blocker in action
  composer.value = "ur so dumb, nobody wants u on our team";
  evaluate();
})();
