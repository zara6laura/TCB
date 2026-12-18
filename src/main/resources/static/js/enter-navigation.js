(function () {
    function isEditable(element) {
        if (!element || element.disabled || element.readOnly) {
            return false;
        }

        if (element.tagName === "SELECT") {
            return true;
        }

        if (element.tagName !== "INPUT") {
            return false;
        }

        return !["hidden", "button", "submit", "reset", "checkbox", "radio", "file", "image"].includes(element.type);
    }

    function isVisible(element) {
        return !!(element.offsetWidth || element.offsetHeight || element.getClientRects().length);
    }

    function initializeForm(form) {
        if (!form || form.dataset.enterNavigation === "true") {
            return;
        }
        form.dataset.enterNavigation = "true";

        form.addEventListener("keydown", function (event) {
            if (event.key !== "Enter" || event.isComposing || event.shiftKey || event.altKey || event.ctrlKey || event.metaKey) {
                return;
            }

            const target = event.target;
            if (!isEditable(target)) {
                return;
            }

            const editable = Array.from(form.querySelectorAll("input, select"))
                .filter(function (element) {
                    return isEditable(element) && isVisible(element);
                });
            const currentIndex = editable.indexOf(target);
            if (currentIndex < 0) {
                return;
            }

            event.preventDefault();
            if (currentIndex < editable.length - 1) {
                editable[currentIndex + 1].focus();
                if (typeof editable[currentIndex + 1].select === "function" &&
                    editable[currentIndex + 1].tagName === "INPUT") {
                    editable[currentIndex + 1].select();
                }
            } else if (typeof form.requestSubmit === "function") {
                form.requestSubmit();
            } else {
                form.submit();
            }
        });
    }

    function initializeAll() {
        document.querySelectorAll("form").forEach(initializeForm);
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", initializeAll);
    } else {
        initializeAll();
    }

    if (window.MutationObserver) {
        const observer = new MutationObserver(function () {
            initializeAll();
        });
        observer.observe(document.documentElement, { childList: true, subtree: true });
    }
})();
