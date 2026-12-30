(function () {
  "use strict";

  var I18N = window.TETHER_I18N;
  var tokenMeta = document.querySelector('meta[name="tether-token"]');
  var token = tokenMeta ? tokenMeta.content : "";

  var el = {
    root: document.documentElement,
    brandSub: document.getElementById("brandSub"),
    langButton: document.getElementById("langButton"),
    langFlag: document.getElementById("langFlag"),
    langCode: document.getElementById("langCode"),
    eyebrow: document.getElementById("eyebrow"),
    segments: document.getElementById("segments"),
    statusWord: document.getElementById("statusWord"),
    statusDetail: document.getElementById("statusDetail"),
    errorBox: document.getElementById("errorBox"),
    errorText: document.getElementById("errorText"),
    retryBtn: document.getElementById("retryBtn"),
    toggleBtn: document.getElementById("toggleBtn"),
    linkStrip: document.getElementById("linkStrip"),
    linkPc: document.getElementById("linkPc"),
    linkLan: document.getElementById("linkLan"),
    configTitle: document.getElementById("configTitle"),
    copyBtn: document.getElementById("copyBtn"),
    configText: document.getElementById("configText"),
    portLabel: document.getElementById("portLabel"),
    portInput: document.getElementById("portInput"),
    appLabel: document.getElementById("appLabel"),
    quitBtn: document.getElementById("quitBtn"),
    footerProtocol: document.getElementById("footerProtocol"),
    langOverlay: document.getElementById("langOverlay"),
    langTitle: document.getElementById("langTitle"),
    langSubtitle: document.getElementById("langSubtitle"),
    langClose: document.getElementById("langClose"),
    langList: document.getElementById("langList"),
    consoleSection: document.getElementById("console"),
    consoleTitle: document.getElementById("consoleTitle"),
    consoleLive: document.getElementById("consoleLive"),
    consoleClear: document.getElementById("consoleClear"),
    consoleLog: document.getElementById("consoleLog")
  };

  var state = {
    loaded: false,
    running: false,
    busy: "",
    closing: false,
    quit: false,
    port: 8080,
    activePort: 8080,
    addresses: [],
    lang: "en",
    error: null,
    retry: null,
    log: []
  };

  var copyResetTimer = null;
  var lastConsoleKey = "";
  var consoleRendered = false;

  function strings() {
    return I18N.strings[state.lang] || I18N.strings.en;
  }

  function t(key) {
    var value = strings()[key];
    return value === undefined ? key : value;
  }

  function format(key, port) {
    return t(key).replace("%d", String(port));
  }

  function api(path, body) {
    var headers = { "X-Tether-Token": token };
    var init = { method: "GET", headers: headers, cache: "no-store" };
    if (body !== undefined) {
      init.method = "POST";
      init.headers["Content-Type"] = "application/json";
      init.body = JSON.stringify(body);
    }
    return fetch(path, init).then(function (res) {
      return res.json().catch(function () { return {}; }).then(function (data) {
        if (!res.ok || data.ok === false) {
          var info = (data && data.error) || {};
          var err = new Error(info.code || "http");
          err.code = info.code || "http";
          err.port = info.port || 0;
          throw err;
        }
        return data;
      });
    });
  }

  function applyState(data) {
    state.loaded = true;
    state.running = !!data.running;
    state.port = data.port || 8080;
    state.activePort = data.activePort || state.port;
    state.addresses = Array.isArray(data.addresses) ? data.addresses : [];
    if (data.lang && I18N.strings[data.lang]) {
      state.lang = data.lang;
    }
    state.log = Array.isArray(data.log) ? data.log : [];
  }

  function configBlock() {
    var port = state.running ? state.activePort : previewPort();
    var address = state.addresses[0] || "127.0.0.1";
    var proxy = "http://" + address + ":" + port;
    return "HTTP_PROXY=" + proxy + "\nHTTPS_PROXY=" + proxy + "\nNO_PROXY=localhost,127.0.0.1";
  }

  function previewPort() {
    var value = parseInt(el.portInput.value, 10);
    if (!isNaN(value) && value >= 1024 && value <= 65535) {
      return value;
    }
    return state.port;
  }

  function localize() {
    var s = strings();
    el.root.lang = state.lang;
    document.title = "TetherProxy";
    el.brandSub.textContent = s.brand_sub;
    el.langCode.textContent = state.lang.toUpperCase();
    el.langFlag.innerHTML = I18N.flags[state.lang];
    el.langButton.setAttribute("aria-label", s.language_button_desc);
    el.eyebrow.textContent = s.status_eyebrow;
    el.linkPc.textContent = s.link_this_pc;
    el.linkLan.textContent = s.link_lan;
    el.configTitle.textContent = s.config_title;
    el.portLabel.textContent = s.port_title;
    el.appLabel.textContent = s.app_title;
    el.langTitle.textContent = s.language_title;
    el.langSubtitle.textContent = s.language_subtitle;
    el.langClose.setAttribute("aria-label", s.language_close_desc);
    el.retryBtn.textContent = s.error_retry;
    el.quitBtn.textContent = s.btn_quit;
    el.copyBtn.setAttribute("aria-label", s.config_copy + " " + s.config_title);
    el.consoleTitle.textContent = s.console_title;
    el.consoleLive.textContent = s.console_live;
    el.consoleClear.textContent = s.console_clear;
    el.consoleSection.setAttribute("aria-label", s.console_title);

    if (!state.busy) {
      el.toggleBtn.textContent = state.running ? s.btn_stop : s.btn_start;
    }
    if (!copyResetTimer) {
      el.copyBtn.textContent = s.config_copy;
    }
  }

  function errorMessage() {
    if (!state.error) {
      return "";
    }
    if (state.error.code === "invalid_port") {
      return t("error_invalid_port");
    }
    if (state.error.code === "port_busy") {
      return format("error_port_busy", state.error.port || previewPort());
    }
    if (state.error.code === "network") {
      return t("error_network");
    }
    return t("error_http");
  }

  function makeSpan(parent, className, text) {
    var node = document.createElement("span");
    if (className) {
      node.className = className;
    }
    if (text !== undefined) {
      node.textContent = text;
    }
    parent.appendChild(node);
    return node;
  }

  function consoleTag(entry) {
    var s = strings();
    if (entry.kind === "app") {
      return { text: s.console_kind_start, hot: true };
    }
    if (entry.kind === "proxy") {
      return { text: "PROXY", hot: true };
    }
    if (entry.kind === "http") {
      return { text: String(entry.action || "GET").toUpperCase(), hot: false };
    }
    if (entry.kind === "connect") {
      return { text: "CONNECT", hot: false };
    }
    if (entry.kind === "error") {
      return { text: s.console_kind_error, hot: true };
    }
    return { text: String(entry.kind || "").toUpperCase(), hot: false };
  }

  function renderConsole() {
    var s = strings();
    var log = state.log || [];
    var offline = state.quit || (!state.loaded && !!state.error);
    el.consoleSection.classList.toggle("offline", offline);
    el.consoleClear.disabled = offline || !!state.busy || log.length === 0;

    var key = state.lang + "|" + JSON.stringify(log);
    if (key === lastConsoleKey) {
      return;
    }
    lastConsoleKey = key;

    var nearBottom = true;
    if (consoleRendered) {
      nearBottom = el.consoleLog.scrollHeight - el.consoleLog.scrollTop - el.consoleLog.clientHeight < 28;
    }
    el.consoleLog.textContent = "";

    if (!log.length) {
      var emptyRow = document.createElement("div");
      emptyRow.className = "cl empty";
      makeSpan(emptyRow, "ts", "--:--:--");
      makeSpan(emptyRow, "tag", "·");
      makeSpan(emptyRow, "msg", s.console_empty);
      el.consoleLog.appendChild(emptyRow);
    } else {
      log.forEach(function (entry) {
        var row = document.createElement("div");
        row.className = "cl";
        makeSpan(row, "ts", entry.time || "");
        var tagInfo = consoleTag(entry);
        makeSpan(row, "tag" + (tagInfo.hot ? " tag-hot" : ""), tagInfo.text);
        var msg = document.createElement("span");
        msg.className = "msg";

        if (entry.kind === "app") {
          var title = document.createElement("b");
          title.textContent = entry.target || "";
          msg.appendChild(title);
          if (entry.detail) {
            makeSpan(msg, "extra", s.console_panel + " " + entry.detail);
          }
        } else if (entry.kind === "proxy") {
          var verb = entry.action === "stop" ? s.console_stopped : s.console_listening;
          msg.appendChild(document.createTextNode(verb + " "));
          var hostPort = document.createElement("b");
          hostPort.textContent = entry.target || "";
          msg.appendChild(hostPort);
        } else if (entry.kind === "http") {
          var url = document.createElement("b");
          url.textContent = entry.target || "";
          msg.appendChild(url);
          if (entry.result) {
            var code = parseInt(entry.result, 10);
            var cls = !isNaN(code) && code >= 400 ? "bad" : "ok";
            makeSpan(msg, cls, entry.result);
          }
          if (entry.detail) {
            makeSpan(msg, "extra", entry.detail);
          }
        } else if (entry.kind === "connect") {
          var connectTarget = document.createElement("b");
          connectTarget.textContent = entry.target || "";
          msg.appendChild(connectTarget);
          var label = entry.action === "open" ? s.console_open : (entry.action === "close" ? s.console_closed : s.console_failed);
          var labelClass = entry.action === "open" ? "ok" : (entry.action === "close" ? "done" : "bad");
          makeSpan(msg, labelClass, label);
          if (entry.detail) {
            makeSpan(msg, "extra", entry.detail);
          }
        } else if (entry.kind === "error") {
          msg.className = "msg error";
          var portNumber = parseInt(entry.target, 10);
          if (entry.action === "port_busy" && !isNaN(portNumber)) {
            msg.textContent = format("error_port_busy", portNumber);
          } else {
            msg.textContent = entry.target || s.console_kind_error;
          }
        } else {
          msg.textContent = entry.target || "";
        }

        row.appendChild(msg);
        el.consoleLog.appendChild(row);
      });
    }

    if (!consoleRendered || nearBottom) {
      el.consoleLog.scrollTop = el.consoleLog.scrollHeight;
    }
    consoleRendered = true;
  }

  function render() {
    localize();
    var s = strings();
    renderConsole();

    el.segments.classList.toggle("active", state.running);
    el.linkStrip.classList.toggle("active", state.running);
    el.statusWord.classList.toggle("is-active", state.running && state.loaded && !state.quit);

    if (!state.loaded && !state.error) {
      el.statusWord.textContent = "…";
      el.statusDetail.textContent = s.config_loading;
      el.configText.textContent = s.config_loading;
      el.toggleBtn.disabled = true;
      el.copyBtn.disabled = true;
      el.portInput.disabled = true;
      el.langButton.disabled = true;
      el.quitBtn.disabled = true;
      el.errorBox.hidden = true;
      return;
    }

    if (!state.loaded && state.error) {
      el.statusWord.textContent = s.status_word_error;
      el.statusDetail.textContent = t("error_network");
      el.configText.textContent = s.config_placeholder;
    } else if (state.quit) {
      el.statusWord.textContent = s.status_word_stopped;
      el.statusDetail.textContent = s.status_detail_closed;
    } else if (state.running) {
      el.statusWord.textContent = s.status_word_active;
      el.statusDetail.textContent = format("status_detail_active", state.activePort);
    } else {
      el.statusWord.textContent = s.status_word_stopped;
      if (state.busy === "start") {
        el.statusDetail.textContent = format("status_detail_starting", previewPort());
      } else {
        el.statusDetail.textContent = s.status_detail_stopped;
      }
    }

    if (state.loaded) {
      el.configText.textContent = configBlock();
    }

    if (state.busy === "start") {
      el.toggleBtn.textContent = format("status_detail_starting", previewPort());
    } else if (state.busy === "stop") {
      el.toggleBtn.textContent = s.status_detail_stopping;
    } else if (state.busy === "quit") {
      el.toggleBtn.textContent = state.running ? s.btn_stop : s.btn_start;
    } else {
      el.toggleBtn.textContent = state.running ? s.btn_stop : s.btn_start;
    }
    el.toggleBtn.classList.toggle("is-active", state.running);

    var offline = state.quit || (!state.loaded && !!state.error);
    var busy = !!state.busy || offline;
    el.toggleBtn.disabled = busy;
    el.toggleBtn.setAttribute("aria-busy", state.busy ? "true" : "false");
    el.portInput.disabled = state.running || busy;
    el.langButton.disabled = offline || !!state.busy;
    el.quitBtn.disabled = offline || !!state.busy;
    el.copyBtn.disabled = offline || !state.loaded || !!state.busy;
    if (offline) {
      el.copyBtn.textContent = s.config_copy;
      clearTimeout(copyResetTimer);
      copyResetTimer = null;
    }

    var msg = errorMessage();
    if (msg) {
      el.errorText.textContent = msg;
      el.retryBtn.hidden = !state.retry;
      el.errorBox.hidden = false;
    } else {
      el.errorBox.hidden = true;
      el.retryBtn.hidden = true;
    }

    if (state.error) {
      el.statusDetail.setAttribute("data-error", "true");
    } else {
      el.statusDetail.removeAttribute("data-error");
    }
  }

  function setError(code, port, retry) {
    state.error = { code: code, port: port || 0 };
    state.retry = retry || null;
  }

  function clearError() {
    state.error = null;
    state.retry = null;
  }

  function handleFailure(err, retry) {
    if (err && err.code === "network") {
      setError("network", 0, retry);
    } else if (err && err.code === "invalid_port") {
      setError("invalid_port", 0, retry);
    } else if (err && err.code === "port_busy") {
      setError("port_busy", err.port || 0, retry);
    } else {
      setError("http", 0, retry);
    }
  }

  function loadState() {
    clearError();
    state.busy = "load";
    render();
    api("/api/state").then(function (data) {
      applyState(data);
      state.busy = "";
      el.portInput.value = String(state.running ? state.activePort : state.port);
      render();
    }).catch(function (err) {
      state.busy = "";
      state.loaded = false;
      setError("network", 0, loadState);
      render();
    });
  }

  function startProxy(port) {
    clearError();
    state.busy = "start";
    render();
    api("/api/start", { port: port }).then(function (data) {
      applyState(data);
      state.busy = "";
      el.portInput.value = String(state.activePort);
      render();
    }).catch(function (err) {
      state.busy = "";
      handleFailure(err, function () { startProxy(port); });
      render();
    });
  }

  function stopProxy() {
    clearError();
    state.busy = "stop";
    render();
    api("/api/stop", {}).then(function (data) {
      applyState(data);
      state.busy = "";
      el.portInput.value = String(state.port);
      render();
    }).catch(function (err) {
      state.busy = "";
      handleFailure(err, stopProxy);
      render();
    });
  }

  function onToggle() {
    if (state.busy || state.quit || !state.loaded) {
      return;
    }
    if (state.running) {
      stopProxy();
      return;
    }
    var raw = el.portInput.value.trim();
    if (!/^[0-9]{1,5}$/.test(raw)) {
      setError("invalid_port", 0, null);
      render();
      return;
    }
    var port = parseInt(raw, 10);
    if (port < 1024 || port > 65535) {
      setError("invalid_port", 0, null);
      render();
      return;
    }
    startProxy(port);
  }

  function onPortInput() {
    var digits = el.portInput.value.replace(/[^0-9]/g, "").slice(0, 5);
    if (digits !== el.portInput.value) {
      el.portInput.value = digits;
    }
    if (state.error && state.error.code === "invalid_port") {
      clearError();
    }
    if (state.loaded && !state.running && !state.quit) {
      el.configText.textContent = configBlock();
    }
    render();
  }

  function copyConfig() {
    var text = el.configText.textContent;
    function done(ok) {
      clearTimeout(copyResetTimer);
      el.copyBtn.textContent = ok ? t("config_copied") : t("config_copy_failed");
      copyResetTimer = setTimeout(function () {
        copyResetTimer = null;
        el.copyBtn.textContent = t("config_copy");
      }, 1800);
    }
    function fallback() {
      var area = document.createElement("textarea");
      area.value = text;
      area.setAttribute("readonly", "");
      area.className = "copy-proxy";
      document.body.appendChild(area);
      area.select();
      var ok = false;
      try {
        ok = document.execCommand("copy");
      } catch (e) {
        ok = false;
      }
      document.body.removeChild(area);
      done(ok);
    }
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(function () { done(true); }, fallback);
    } else {
      fallback();
    }
  }

  function quitApp() {
    if (state.busy || state.quit) {
      return;
    }
    clearError();
    state.busy = "quit";
    render();
    api("/api/quit", {}).then(function () {
      state.busy = "";
      state.quit = true;
      state.running = false;
      closeLanguages(false);
      render();
    }).catch(function (err) {
      state.busy = "";
      handleFailure(err, quitApp);
      render();
    });
  }

  function clearConsole() {
    if (state.busy || state.quit || !state.loaded) {
      return;
    }
    api("/api/console/clear", {}).then(function (data) {
      applyState(data);
      render();
    }).catch(function () {});
  }

  function refreshState() {
    if (document.visibilityState !== "visible" || state.quit || state.busy || !state.loaded) {
      return;
    }
    api("/api/state").then(function (data) {
      if (state.busy || state.quit) {
        return;
      }
      applyState(data);
      render();
    }).catch(function () {});
  }

  function onRetry() {
    var retry = state.retry;
    if (typeof retry === "function") {
      retry();
    }
  }

  var lastFocus = null;

  function trapFocus(event) {
    if (event.key !== "Tab") {
      return;
    }
    var nodes = el.langList.querySelectorAll("button");
    if (!nodes.length) {
      return;
    }
    var first = nodes[0];
    var last = nodes[nodes.length - 1];
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault();
      last.focus();
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault();
      el.langClose.focus();
    } else if (document.activeElement === el.langClose && event.shiftKey) {
      event.preventDefault();
      last.focus();
    } else if (document.activeElement === el.langClose && !event.shiftKey) {
      event.preventDefault();
      first.focus();
    }
  }

  function openLanguages() {
    if (el.langButton.disabled) {
      return;
    }
    lastFocus = document.activeElement;
    el.langList.innerHTML = "";
    I18N.codes.forEach(function (code) {
      var row = document.createElement("button");
      row.type = "button";
      row.className = "lang-row";
      row.setAttribute("aria-current", code === state.lang ? "true" : "false");
      row.setAttribute("data-lang", code);
      var flag = document.createElement("span");
      flag.className = "flag";
      flag.innerHTML = I18N.flags[code];
      var name = document.createElement("span");
      name.textContent = I18N.names[code];
      var check = document.createElement("span");
      check.className = "lang-check";
      check.setAttribute("aria-hidden", "true");
      check.textContent = "✓";
      row.appendChild(flag);
      row.appendChild(name);
      row.appendChild(check);
      row.addEventListener("click", function () { chooseLanguage(code); });
      el.langList.appendChild(row);
    });
    el.langOverlay.hidden = false;
    el.langButton.setAttribute("aria-expanded", "true");
    var selected = el.langList.querySelector('[aria-current="true"]') || el.langList.querySelector("button");
    if (selected) {
      selected.focus();
    }
  }

  function closeLanguages(restoreFocus) {
    if (el.langOverlay.hidden) {
      return;
    }
    el.langOverlay.hidden = true;
    el.langButton.setAttribute("aria-expanded", "false");
    if (restoreFocus !== false && lastFocus && typeof lastFocus.focus === "function") {
      lastFocus.focus();
    }
  }

  function chooseLanguage(code) {
    if (code === state.lang) {
      closeLanguages();
      return;
    }
    var previous = state.lang;
    state.lang = code;
    localize();
    render();
    api("/api/lang", { lang: code }).then(function (data) {
      applyState(data);
      closeLanguages();
      render();
    }).catch(function (err) {
      state.lang = previous;
      closeLanguages();
      handleFailure(err, loadState);
      render();
    });
  }

  el.langButton.addEventListener("click", openLanguages);
  el.langClose.addEventListener("click", function () { closeLanguages(); });
  el.langOverlay.addEventListener("mousedown", function (event) {
    if (event.target === el.langOverlay) {
      closeLanguages();
    }
  });
  document.addEventListener("keydown", function (event) {
    if (!el.langOverlay.hidden) {
      if (event.key === "Escape") {
        event.preventDefault();
        closeLanguages();
      } else {
        trapFocus(event);
      }
    }
  });
  el.toggleBtn.addEventListener("click", onToggle);
  el.portInput.addEventListener("input", onPortInput);
  el.portInput.addEventListener("blur", function () {
    if (state.loaded && !state.running && !state.quit) {
      el.configText.textContent = configBlock();
    }
  });
  el.copyBtn.addEventListener("click", copyConfig);
  el.quitBtn.addEventListener("click", quitApp);
  el.retryBtn.addEventListener("click", onRetry);
  el.consoleClear.addEventListener("click", clearConsole);

  render();
  loadState();
  setInterval(refreshState, 1000);
})();
