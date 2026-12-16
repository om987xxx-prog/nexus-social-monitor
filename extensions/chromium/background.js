/**
 * NEXUS KindSpace Background Worker (Chromium MV3 / Gecko WebExtension)
 * Stores anonymous safety counters only (never stores typed message content).
 */
(function () {
  "use strict";

  const ext = typeof browser !== "undefined" ? browser : chrome;

  const DEFAULT_SETTINGS = {
    enabled: true,
    strictness: "balanced",
    apiKey: "",
    statsBlocked: 0,
    statsRewritten: 0,
    statsPiiMasked: 0
  };

  function getStorage(keys) {
    return new Promise((resolve) => {
      try {
        const res = ext.storage.local.get(keys, (items) => {
          resolve(items || {});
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

  ext.runtime.onInstalled.addListener(async () => {
    const existing = await getStorage(Object.keys(DEFAULT_SETTINGS));
    const toWrite = {};
    for (const [k, v] of Object.entries(DEFAULT_SETTINGS)) {
      if (existing[k] === undefined) toWrite[k] = v;
    }
    if (Object.keys(toWrite).length > 0) {
      await setStorage(toWrite);
    }
  });

  ext.runtime.onMessage.addListener((message, _sender, sendResponse) => {
    if (!message || !message.type) return false;

    if (message.type === "NEXUS_GET_SETTINGS") {
      getStorage(Object.keys(DEFAULT_SETTINGS)).then((items) => {
        sendResponse({ ...DEFAULT_SETTINGS, ...items });
      });
      return true;
    }

    if (message.type === "NEXUS_INCREMENT_STAT") {
      const field = message.field;
      if (!["statsBlocked", "statsRewritten", "statsPiiMasked"].includes(field)) {
        sendResponse({ ok: false });
        return false;
      }
      getStorage([field]).then(async (items) => {
        const next = (Number(items[field]) || 0) + 1;
        await setStorage({ [field]: next });
        sendResponse({ ok: true, value: next });
      });
      return true;
    }

    if (message.type === "NEXUS_RESET_STATS") {
      setStorage({
        statsBlocked: 0,
        statsRewritten: 0,
        statsPiiMasked: 0
      }).then(() => sendResponse({ ok: true }));
      return true;
    }

    return false;
  });
})();
