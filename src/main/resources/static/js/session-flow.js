(function () {
    const config = window.__SESSION_FLOW_CONFIG || {};
    const keepAliveUrl = config.keepAliveUrl || "/session/keepalive";
    const logoutUrl = config.logoutUrl || "/logout";
    const csrfHeader = config.csrfHeader || "";
    const csrfToken = config.csrfToken || "";
    const inactivitySeconds = Number(config.inactivitySeconds || 60);
    const extendGraceSeconds = Number(config.extendGraceSeconds || 30);
    const inactivityMs = Math.max(1000, inactivitySeconds * 1000);
    const graceMs = Math.max(0, extendGraceSeconds * 1000);

    let idleTimerId = null;
    let graceTimerId = null;
    let graceMode = false;

    function clearTimers() {
        if (idleTimerId !== null) {
            window.clearTimeout(idleTimerId);
            idleTimerId = null;
        }
        if (graceTimerId !== null) {
            window.clearTimeout(graceTimerId);
            graceTimerId = null;
        }
    }

    function scheduleIdleTimer() {
        clearTimers();
        graceMode = false;
        idleTimerId = window.setTimeout(startGraceWindow, inactivityMs);
    }

    function keepAlive() {
        const headers = {};
        if (csrfHeader && csrfToken) {
            headers[csrfHeader] = csrfToken;
        }
        return fetch(keepAliveUrl, {
            method: "POST",
            credentials: "same-origin",
            headers: headers
        }).then(function (response) {
            return response.status >= 200 && response.status < 300;
        }).catch(function () {
            return false;
        });
    }

    function redirectToTimeout() {
        window.location.assign("/login?timeout=1");
    }

    function executeLogout() {
        const form = document.createElement("form");
        form.method = "POST";
        form.action = logoutUrl;
        if (csrfToken) {
            const csrfInput = document.createElement("input");
            csrfInput.type = "hidden";
            csrfInput.name = "_csrf";
            csrfInput.value = csrfToken;
            form.appendChild(csrfInput);
        }
        document.body.appendChild(form);
        form.submit();
    }

    function startGraceWindow() {
        graceMode = true;
        if (graceMs <= 0) {
            executeLogout();
            return;
        }
        graceTimerId = window.setTimeout(executeLogout, graceMs);
    }

    function onUserActivity() {
        if (!graceMode) {
            scheduleIdleTimer();
            return;
        }
        keepAlive().then(function (ok) {
            if (!ok) {
                redirectToTimeout();
                return;
            }
            scheduleIdleTimer();
        });
    }

    ["click", "keydown", "mousemove", "scroll", "touchstart"].forEach(function (eventName) {
        document.addEventListener(eventName, onUserActivity, { passive: true });
    });

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", scheduleIdleTimer);
    } else {
        scheduleIdleTimer();
    }
})();
