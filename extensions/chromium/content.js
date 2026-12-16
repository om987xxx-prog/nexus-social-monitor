/**
 * NEXUS KindSpace Content Script
 * Grammarly-style floating tone badge + hard blocker for harassing/rude messages & comments.
 */
(function () {
  "use strict";

  const ext = typeof browser !== "undefined" ? browser : chrome;
  const Guardrails = window.NexusGuardrails;
  if (!Guardrails) return;

  let settings = {
    enabled: true,
    strictness: "balanced",
    apiKey: ""
  };

  let activeTarget = null;
  let lastAnalysis = null;
  let popoverOpen = false;
  let analyzeTimer = null;

  // Floating UI elements (created once, scoped via nexus-ext-* class names)
  const badgeBtn = document.createElement("button");
  badgeBtn.type = "button";
  badgeBtn.className = "nexus-ext-badge";
  badgeBtn.setAttribute("aria-label", "NEXUS Safety Check");

  const badgeDot = document.createElement("span");
  badgeDot.className = "nexus-ext-dot";
  const badgeLabel = document.createElement("span");
  badgeLabel.className = "nexus-ext-badge-label";
  badgeLabel.textContent = "NEXUS";
  badgeBtn.appendChild(badgeDot);
  badgeBtn.appendChild(badgeLabel);

  const popover = document.createElement("div");
  popover.className = "nexus-ext-popover";
  popover.setAttribute("role", "dialog");
  popover.setAttribute("aria-label", "NEXUS KindSpace Assistant");
  popover.style.display = "none";

  function sendBgMessage(payload) {
    try {
      const res = ext.runtime.sendMessage(payload, () => {
        void ext.runtime.lastError;
      });
      if (res && typeof res.catch === "function") res.catch(() => {});
    } catch (_) {}
  }

  function loadSettings() {
    try {
      const res = ext.runtime.sendMessage({ type: "NEXUS_GET_SETTINGS" }, (resp) => {
        if (resp && typeof resp === "object") {
          settings = { ...settings, ...resp };
          if (activeTarget) evaluateTarget(activeTarget);
        }
      });
      if (res && typeof res.then === "function") {
        res.then((resp) => {
          if (resp && typeof resp === "object") {
            settings = { ...settings, ...resp };
            if (activeTarget) evaluateTarget(activeTarget);
          }
        }).catch(() => {});
      }
    } catch (_) {}
  }

  if (ext.storage && ext.storage.onChanged) {
    ext.storage.onChanged.addListener((changes) => {
      let dirty = false;
      for (const k of ["enabled", "strictness", "apiKey"]) {
        if (changes[k]) {
          settings[k] = changes[k].newValue;
          dirty = true;
        }
      }
      if (dirty) {
        if (!settings.enabled) {
          hideAllUi();
        } else if (activeTarget) {
          evaluateTarget(activeTarget);
        }
      }
    });
  }

  function isEditableField(el) {
    if (!el || el.nodeType !== Node.ELEMENT_NODE) return false;
    if (el.closest && el.closest(".nexus-ext-popover, .nexus-ext-badge")) return false;
    if (el.disabled || el.readOnly) return false;

    const tag = el.tagName;
    if (tag === "TEXTAREA") return true;
    if (tag === "INPUT") {
      const type = (el.getAttribute("type") || "text").toLowerCase();
      return ["text", "search", "email", "url", ""].includes(type);
    }
    if (el.isContentEditable) {
      const editableHost = el.closest('[contenteditable="true"], [contenteditable=""], [role="textbox"]');
      return Boolean(editableHost);
    }
    return false;
  }

  function resolveEditableHost(el) {
    if (!el || el.nodeType !== Node.ELEMENT_NODE) return null;
    if (el.tagName === "TEXTAREA" || el.tagName === "INPUT") return el;
    return el.closest('[contenteditable="true"], [contenteditable=""], [role="textbox"]') || el;
  }

  function getElementText(el) {
    if (!el) return "";
    if (el.tagName === "TEXTAREA" || el.tagName === "INPUT") {
      return el.value || "";
    }
    return el.innerText || el.textContent || "";
  }

  function replaceElementText(el, nextText) {
    if (!el) return;
    el.focus();
    if (el.tagName === "TEXTAREA" || el.tagName === "INPUT") {
      const proto = el.tagName === "TEXTAREA"
        ? window.HTMLTextAreaElement.prototype
        : window.HTMLInputElement.prototype;
      const descriptor = Object.getOwnPropertyDescriptor(proto, "value");
      if (descriptor && descriptor.set) {
        descriptor.set.call(el, nextText);
      } else {
        el.value = nextText;
      }
      el.dispatchEvent(new Event("input", { bubbles: true }));
      el.dispatchEvent(new Event("change", { bubbles: true }));
    } else {
      // ContentEditable support (works with React/Vue/Discord/WhatsApp/YouTube)
      try {
        const selection = window.getSelection();
        const range = document.createRange();
        range.selectNodeContents(el);
        selection.removeAllRanges();
        selection.addRange(range);
        const inserted = document.execCommand("insertText", false, nextText);
        if (!inserted) {
          el.textContent = nextText;
          el.dispatchEvent(new InputEvent("input", { bubbles: true, data: nextText, inputType: "insertText" }));
        }
      } catch (_) {
        el.textContent = nextText;
        el.dispatchEvent(new Event("input", { bubbles: true }));
      }
    }
    evaluateTarget(el);
  }

  function mountUiIfNeeded() {
    if (!document.body) return;
    if (!badgeBtn.isConnected) document.body.appendChild(badgeBtn);
    if (!popover.isConnected) document.body.appendChild(popover);
  }

  function hideAllUi() {
    badgeBtn.style.display = "none";
    popover.style.display = "none";
    popoverOpen = false;
  }

  function positionUi() {
    if (!activeTarget || !activeTarget.isConnected || !settings.enabled) {
      hideAllUi();
      return;
    }
    const rect = activeTarget.getBoundingClientRect();
    if (rect.width < 40 || rect.height < 20 || rect.bottom < 0 || rect.top > window.innerHeight) {
      badgeBtn.style.display = "none";
      popover.style.display = "none";
      return;
    }

    mountUiIfNeeded();
    badgeBtn.style.display = "inline-flex";

    const badgeTop = Math.min(window.innerHeight - 36, Math.max(8, rect.bottom - 32));
    const badgeLeft = Math.min(window.innerWidth - 150, Math.max(8, rect.right - 134));
    badgeBtn.style.top = `${badgeTop}px`;
    badgeBtn.style.left = `${badgeLeft}px`;

    if (popoverOpen) {
      popover.style.display = "block";
      const popWidth = Math.min(340, window.innerWidth - 20);
      popover.style.width = `${popWidth}px`;
      const popHeight = popover.offsetHeight || 240;
      const spaceBelow = window.innerHeight - rect.bottom;
      const popTop = spaceBelow >= popHeight + 12
        ? rect.bottom + 8
        : Math.max(8, rect.top - popHeight - 8);
      const popLeft = Math.min(window.innerWidth - popWidth - 10, Math.max(10, rect.right - popWidth));
      popover.style.top = `${popTop}px`;
      popover.style.left = `${popLeft}px`;
    } else {
      popover.style.display = "none";
    }
  }

  function clearNode(node) {
    while (node.firstChild) node.removeChild(node.firstChild);
  }

  function renderPopover(analysis) {
    clearNode(popover);

    const header = document.createElement("div");
    header.className = "nexus-ext-pop-header";

    const titleWrap = document.createElement("div");
    const kicker = document.createElement("div");
    kicker.className = "nexus-ext-kicker";
    kicker.textContent = "NEXUS KindSpace Guard";
    const title = document.createElement("div");
    title.className = `nexus-ext-title status-${analysis.status.toLowerCase()}`;
    title.textContent = analysis.title;
    titleWrap.appendChild(kicker);
    titleWrap.appendChild(title);

    const closeBtn = document.createElement("button");
    closeBtn.type = "button";
    closeBtn.className = "nexus-ext-close";
    closeBtn.textContent = "×";
    closeBtn.setAttribute("aria-label", "Close NEXUS popover");
    closeBtn.addEventListener("click", () => {
      popoverOpen = false;
      positionUi();
    });

    header.appendChild(titleWrap);
    header.appendChild(closeBtn);
    popover.appendChild(header);

    const desc = document.createElement("p");
    desc.className = "nexus-ext-desc";
    desc.textContent = analysis.explanation;
    popover.appendChild(desc);

    if (analysis.flaggedPhrases && analysis.flaggedPhrases.length > 0) {
      const chipRow = document.createElement("div");
      chipRow.className = "nexus-ext-chips";
      analysis.flaggedPhrases.forEach((phrase) => {
        const chip = document.createElement("span");
        chip.className = "nexus-ext-flag-chip";
        chip.textContent = `"${phrase}"`;
        chipRow.appendChild(chip);
      });
      popover.appendChild(chipRow);
    }

    if (analysis.pii && analysis.pii.hasPii) {
      const maskBtn = document.createElement("button");
      maskBtn.type = "button";
      maskBtn.className = "nexus-ext-mask-btn";
      maskBtn.textContent = `Mask personal info (${analysis.pii.categories.join(", ")})`;
      maskBtn.addEventListener("click", () => {
        if (activeTarget) {
          replaceElementText(activeTarget, analysis.pii.maskedText);
          sendBgMessage({ type: "NEXUS_INCREMENT_STAT", field: "statsPiiMasked" });
          popoverOpen = false;
          positionUi();
        }
      });
      popover.appendChild(maskBtn);
    }

    if (analysis.status === "CRISIS") {
      const crisisBox = document.createElement("div");
      crisisBox.className = "nexus-ext-crisis-box";
      const crisisHeading = document.createElement("div");
      crisisHeading.className = "nexus-ext-crisis-title";
      crisisHeading.textContent = "Free Helplines (Always Available)";
      crisisBox.appendChild(crisisHeading);

      analysis.helplines.forEach((h) => {
        const line = document.createElement("div");
        line.className = "nexus-ext-helpline-row";
        line.textContent = `${h.number} — ${h.name} (${h.note})`;
        crisisBox.appendChild(line);
      });
      popover.appendChild(crisisBox);
    }

    if (analysis.rewrites && analysis.rewrites.length > 0) {
      const subHeading = document.createElement("div");
      subHeading.className = "nexus-ext-subhead";
      subHeading.textContent = "Click to replace with a calmer message:";
      popover.appendChild(subHeading);

      const list = document.createElement("div");
      list.className = "nexus-ext-rewrite-list";
      analysis.rewrites.forEach((opt) => {
        const card = document.createElement("button");
        card.type = "button";
        card.className = "nexus-ext-rewrite-btn";

        const pill = document.createElement("span");
        pill.className = "nexus-ext-style-pill";
        pill.textContent = opt.style;

        const txt = document.createElement("span");
        txt.className = "nexus-ext-rewrite-text";
        txt.textContent = opt.text;

        card.appendChild(pill);
        card.appendChild(txt);
        card.addEventListener("click", () => {
          if (activeTarget) {
            replaceElementText(activeTarget, opt.text);
            sendBgMessage({ type: "NEXUS_INCREMENT_STAT", field: "statsRewritten" });
            popoverOpen = false;
            positionUi();
          }
        });
        list.appendChild(card);
      });
      popover.appendChild(list);
    }

    if (settings.apiKey && (analysis.status === "BLOCKED" || analysis.status === "CAUTION")) {
      const aiBtn = document.createElement("button");
      aiBtn.type = "button";
      aiBtn.className = "nexus-ext-ai-btn";
      aiBtn.textContent = "Generate Custom AI Rewrite";
      aiBtn.addEventListener("click", async () => {
        if (!activeTarget) return;
        aiBtn.disabled = true;
        aiBtn.textContent = "Asking NEXUS AI...";
        try {
          const custom = await Guardrails.fetchOptionalAiRewrites(getElementText(activeTarget), settings.apiKey);
          if (custom && custom.length > 0 && lastAnalysis) {
            lastAnalysis = { ...lastAnalysis, rewrites: custom };
            renderPopover(lastAnalysis);
            positionUi();
          } else {
            aiBtn.textContent = "Using built-in calm rewrites";
          }
        } catch (_) {
          aiBtn.textContent = "Using built-in calm rewrites";
        }
      });
      popover.appendChild(aiBtn);
    }
  }

  function evaluateTarget(el) {
    if (!settings.enabled || !el) {
      hideAllUi();
      return;
    }
    const text = getElementText(el);
    const analysis = Guardrails.analyzeText(text, { strictness: settings.strictness });
    lastAnalysis = analysis;

    badgeBtn.dataset.status = analysis.status;
    badgeLabel.textContent = analysis.badgeText;

    if (analysis.shouldBlock) {
      popoverOpen = true;
    } else if (analysis.status === "EMPTY") {
      popoverOpen = false;
    }

    if (popoverOpen) {
      renderPopover(analysis);
    }
    positionUi();
  }

  function triggerBlockedAlert(event) {
    if (event) {
      event.preventDefault();
      event.stopPropagation();
      if (typeof event.stopImmediatePropagation === "function") {
        event.stopImmediatePropagation();
      }
    }
    sendBgMessage({ type: "NEXUS_INCREMENT_STAT", field: "statsBlocked" });
    popoverOpen = true;
    if (lastAnalysis) {
      renderPopover(lastAnalysis);
    }
    positionUi();
    badgeBtn.classList.remove("nexus-ext-shake");
    void badgeBtn.offsetWidth;
    badgeBtn.classList.add("nexus-ext-shake");
  }

  function looksLikeSendButton(btn) {
    if (!btn) return false;
    const label = [
      btn.innerText,
      btn.getAttribute("aria-label"),
      btn.getAttribute("title"),
      btn.getAttribute("data-testid"),
      btn.getAttribute("value")
    ]
      .filter(Boolean)
      .join(" ")
      .toLowerCase();

    return /\b(send|post|reply|comment|tweet|publish|submit|share|chat)\b/.test(label) ||
      btn.type === "submit";
  }

  badgeBtn.addEventListener("click", (e) => {
    e.preventDefault();
    e.stopPropagation();
    popoverOpen = !popoverOpen;
    if (popoverOpen && lastAnalysis) {
      renderPopover(lastAnalysis);
    }
    positionUi();
  });

  document.addEventListener(
    "focusin",
    (e) => {
      const host = resolveEditableHost(e.target);
      if (isEditableField(host)) {
        activeTarget = host;
        evaluateTarget(host);
      }
    },
    true
  );

  document.addEventListener(
    "input",
    (e) => {
      const host = resolveEditableHost(e.target);
      if (isEditableField(host)) {
        activeTarget = host;
        clearTimeout(analyzeTimer);
        analyzeTimer = setTimeout(() => evaluateTarget(host), 90);
      }
    },
    true
  );

  // Block Enter / Ctrl+Enter submission when message is too rude or harassing
  document.addEventListener(
    "keydown",
    (e) => {
      if (!settings.enabled || !activeTarget) return;
      if (e.key !== "Enter") return;

      const host = resolveEditableHost(e.target) || activeTarget;
      if (!isEditableField(host)) return;

      const isSingleLineInput = host.tagName === "INPUT";
      const isContentEditableSend = host.isContentEditable && !e.shiftKey;
      const isCtrlEnter = e.ctrlKey || e.metaKey;

      if (!isSingleLineInput && !isContentEditableSend && !isCtrlEnter) return;

      const live = Guardrails.analyzeText(getElementText(host), { strictness: settings.strictness });
      lastAnalysis = live;
      if (live.shouldBlock) {
        triggerBlockedAlert(e);
      }
    },
    true
  );

  // Block clicking Send / Post / Comment / Reply buttons when active composer is blocked
  document.addEventListener(
    "click",
    (e) => {
      if (!settings.enabled) return;
      const targetEl = e.target && e.target.nodeType === Node.ELEMENT_NODE ? e.target : null;
      if (!targetEl) return;
      if (targetEl.closest(".nexus-ext-popover, .nexus-ext-badge")) return;

      const btn = targetEl.closest('button, input[type="submit"], [role="button"]');
      if (btn && looksLikeSendButton(btn)) {
        const form = btn.closest("form");
        const composer =
          (form && form.querySelector('textarea, input[type="text"], [contenteditable="true"]')) ||
          activeTarget;
        if (composer && isEditableField(composer)) {
          const live = Guardrails.analyzeText(getElementText(composer), { strictness: settings.strictness });
          if (live.shouldBlock) {
            activeTarget = composer;
            lastAnalysis = live;
            triggerBlockedAlert(e);
            return;
          }
        }
      }

      if (popoverOpen && activeTarget && !targetEl.closest('[contenteditable="true"], textarea, input')) {
        popoverOpen = false;
        positionUi();
      }
    },
    true
  );

  // Block standard HTML form submit
  document.addEventListener(
    "submit",
    (e) => {
      if (!settings.enabled) return;
      const form = e.target;
      if (!form || !form.querySelectorAll) return;
      const fields = form.querySelectorAll('textarea, input[type="text"], input[type="search"], [contenteditable="true"]');
      for (const field of fields) {
        const live = Guardrails.analyzeText(getElementText(field), { strictness: settings.strictness });
        if (live.shouldBlock) {
          activeTarget = field;
          lastAnalysis = live;
          triggerBlockedAlert(e);
          return;
        }
      }
    },
    true
  );

  window.addEventListener("scroll", positionUi, true);
  window.addEventListener("resize", positionUi);

  loadSettings();
})();
