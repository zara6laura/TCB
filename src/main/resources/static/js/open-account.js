
(function () {
    const menuItems = document.querySelectorAll(".open-account-menu-item[data-panel-target]");
    const panels = document.querySelectorAll(".menu-panel");
    const relationMainView = document.getElementById("relationMainView");
    const relationSavedView = document.getElementById("relationSavedView");
    const relationNewBtn = document.getElementById("relationNewBtn");
    const relationSaveBtn = document.getElementById("relationSaveBtn");
    const relationAddBtn = document.getElementById("relationAddBtn");
    const relationFormsContainer = document.getElementById("relationFormsContainer");
    const savedTipoRelacion = document.getElementById("savedTipoRelacion");
    const relationSavedBody = document.getElementById("relationSavedBody");
    const accountTariffSelectedText = document.getElementById("accountTariffSelectedText");
    const accountTariffSelect = document.getElementById("accountTariffSelect");
    const accountLookupForm = document.getElementById("accountLookupForm");
    const accountInternalIdInput = document.getElementById("accountInternalIdInput");
    const accountBranchNumberInput = document.getElementById("accountBranchNumberInput");
    const accountLookupOverlay = document.getElementById("accountLookupOverlay");
    const accountLookupPage = document.querySelector(".onboarding-shell");
    const accountLookupMessage = document.getElementById("accountClientLookupMessage");
    const accountLookupMessageText = document.getElementById("accountClientLookupMessageText");
    const accountLookupMessageIcon = document.getElementById("accountClientLookupMessageIcon");
    const accountTitularInput = document.getElementById("accountTitularInput");
    const accountCurpInput = document.getElementById("accountCurpInput");
    const accountDateInput = document.getElementById("accountDateInput");
    const activateAccountBtn = document.getElementById("activateAccountBtn");
    const accountStatusBadge = document.getElementById("accountStatusBadge");
    const accountActivationMessage = document.getElementById("accountActivationMessage");
    const accountActivationMessageText = document.getElementById("accountActivationMessageText");
    const accountActivationMessageIcon = document.getElementById("accountActivationMessageIcon");

    function getJsonHeaders() {
        const csrfConfig = window.__SESSION_FLOW_CONFIG || {};
        const csrfInput = document.querySelector('input[name="_csrf"]');
        const csrfToken = csrfConfig.csrfToken || (csrfInput ? csrfInput.value : "");
        const headers = {
            "Content-Type": "application/json",
            "Accept": "application/json"
        };
        if (csrfConfig.csrfHeader && csrfToken) {
            headers[csrfConfig.csrfHeader] = csrfToken;
        }
        return headers;
    }

    async function readJsonResponse(response, invalidResponseMessage) {
        const responseText = await response.text();
        try {
            return JSON.parse(responseText);
        } catch (error) {
            throw new Error(invalidResponseMessage);
        }
    }

    function keepDigitsOnly(input, maxLength) {
        const digits = input.value.replace(/[^0-9]/g, "").slice(0, maxLength);
        if (input.value !== digits) {
            input.value = digits;
        }
        return digits;
    }

    if (accountLookupForm && accountInternalIdInput) {
        let lookupInProgress = false;

        function setLookupMessage(message, isError) {
            if (!accountLookupMessage) {
                return;
            }
            const text = message || "";
            if (accountLookupMessageText) {
                accountLookupMessageText.textContent = text;
            } else {
                accountLookupMessage.textContent = text;
            }
            accountLookupMessage.hidden = !text;
            accountLookupMessage.classList.toggle("account-feedback--error", !!text && isError);
            accountLookupMessage.classList.toggle("account-feedback--success", !!text && !isError);
            if (accountLookupMessageIcon) {
                accountLookupMessageIcon.classList.toggle("bi-exclamation-circle-fill", isError);
                accountLookupMessageIcon.classList.toggle("bi-check-circle-fill", !isError);
            }
        }

        function clearClientData() {
            if (accountTitularInput) {
                accountTitularInput.value = "";
            }
            if (accountCurpInput) {
                accountCurpInput.value = "";
            }
            if (accountDateInput) {
                accountDateInput.value = "";
            }
            const accountNumAcInput = document.getElementById("accountNumAcInput");
            if (accountNumAcInput) {
                accountNumAcInput.value = "";
            }
            if (accountStatusBadge) {
                accountStatusBadge.textContent = "SOLICITADO";
            }
            if (activateAccountBtn) {
                activateAccountBtn.disabled = true;
            }
            showActivationMessage("", false);
        }

        function setLookupBusy(isBusy) {
            if (accountLookupOverlay) {
                accountLookupOverlay.hidden = !isBusy;
                if (isBusy) {
                    accountLookupOverlay.focus();
                }
            }
            if (accountLookupPage) {
                accountLookupPage.inert = isBusy;
            }
            document.body.classList.toggle("account-lookup-active", isBusy);
            accountLookupForm.setAttribute("aria-busy", String(isBusy));
        }

        async function lookupClient() {
            const internalId = accountInternalIdInput.value;
            const lookupUrl = accountLookupForm.getAttribute("data-lookup-url");
            if (lookupInProgress || !/^\d{10}$/.test(internalId)) {
                return;
            }
            if (!lookupUrl) {
                setLookupMessage("No se pudo iniciar la búsqueda del cliente.", true);
                return;
            }

            const accountTypeInput = accountLookupForm.querySelector('input[name="tipo"]');
            lookupInProgress = true;
            clearClientData();
            setLookupMessage("Buscando cliente...", false);
            setLookupBusy(true);

            try {
                const response = await fetch(lookupUrl, {
                    method: "POST",
                    credentials: "same-origin",
                    headers: getJsonHeaders(),
                    body: JSON.stringify({
                        idCte: internalId,
                        tipo: accountTypeInput ? accountTypeInput.value : ""
                    })
                });
                const result = await readJsonResponse(response, "El servicio devolvió una respuesta inválida.");
                if (!response.ok) {
                    throw new Error(result.message || "No fue posible consultar el cliente.");
                }
                if (!result || typeof result.hasError !== "boolean") {
                    throw new Error("El servicio devolvió una respuesta de búsqueda inválida.");
                }
                if (result.hasError) {
                    setLookupMessage(result.message || "No fue posible consultar el cliente.", true);
                    return;
                }

                if (accountTitularInput) {
                    accountTitularInput.value = result.titular || "";
                }
                if (accountCurpInput) {
                    accountCurpInput.value = result.curp || "";
                }
                if (accountDateInput) {
                    accountDateInput.value = result.fecha || "";
                }
                setLookupMessage(result.message || "Datos del cliente cargados.", false);
                if (activateAccountBtn) {
                    activateAccountBtn.disabled = false;
                }
            } catch (error) {
                setLookupMessage(error.message || "No fue posible consultar el cliente.", true);
            } finally {
                setLookupBusy(false);
                lookupInProgress = false;
                accountInternalIdInput.focus();
            }
        }

        accountLookupForm.addEventListener("submit", function (event) {
            event.preventDefault();
            if (!/^\d{10}$/.test(accountInternalIdInput.value)) {
                accountInternalIdInput.reportValidity();
                return;
            }
            lookupClient();
        });

        accountInternalIdInput.addEventListener("input", function () {
            const internalId = keepDigitsOnly(accountInternalIdInput, 10);
            clearClientData();
            setLookupMessage("", false);
            if (!/^\d{10}$/.test(internalId)) {
                return;
            }
            lookupClient();
        });

        if (accountBranchNumberInput) {
            accountBranchNumberInput.addEventListener("input", function () {
                keepDigitsOnly(accountBranchNumberInput, 4);
            });
        }
    }

    if (accountTariffSelect) {
        const selectedValue = accountTariffSelect.value;
        if (accountTariffSelectedText && selectedValue.indexOf("|") >= 0) {
            accountTariffSelectedText.textContent = selectedValue.split("|").map(function (part) {
                return part.trim();
            }).join(" | ");
        }
    }

    function showActivationMessage(message, isError) {
        if (!accountActivationMessage) {
            return;
        }
        const text = message || "";
        if (accountActivationMessageText) {
            accountActivationMessageText.textContent = text;
        } else {
            accountActivationMessage.textContent = text;
        }
        accountActivationMessage.hidden = !text;
        accountActivationMessage.classList.toggle("account-feedback--error", !!text && isError);
        accountActivationMessage.classList.toggle("account-feedback--success", !!text && !isError);
        accountActivationMessage.classList.toggle("text-danger", isError);
        accountActivationMessage.classList.toggle("text-success", !!text && !isError);
        if (accountActivationMessageIcon) {
            accountActivationMessageIcon.classList.toggle("bi-exclamation-circle-fill", isError);
            accountActivationMessageIcon.classList.toggle("bi-check-circle-fill", !isError);
            accountActivationMessageIcon.classList.toggle("bi-info-circle-fill", !text);
        }
    }

    function getActivationSummary(payload) {
        const respuesta = payload && payload.respuesta;
        if (!respuesta || respuesta.estatus == null) {
            throw new Error("El servicio de activación devolvió una respuesta inválida.");
        }

        const datos = respuesta.datos || {};
        const registro = datos.registros || {};
        const recordDescription = registro.descrip ? registro.descrip.trim() : "";
        const success = recordDescription === "PROCESO CORRECTO";
        const details = [];
        if (registro.clabe) {
            details.push("CLABE: " + registro.clabe.trim());
        }
        if (datos.numTask) {
            details.push("Tarea: " + datos.numTask.trim());
        }
        const errorDescription = respuesta.error && respuesta.error.descError
            ? respuesta.error.descError.trim()
            : "";
        const description = success ? recordDescription : errorDescription || recordDescription;
        const summary = success
            ? "Activación exitosa."
            : description || "La activación fue rechazada (estatus " + respuesta.estatus + ").";

        return {
            success: success,
            accountNumber: registro.numSecAc ? registro.numSecAc.trim() : "",
            message: [summary.trim()].concat(details).join(" | ")
        };
    }

    if (activateAccountBtn) {
        activateAccountBtn.addEventListener("click", async function () {
            const branchInput = document.getElementById("accountBranchNumberInput");
            const branchNumber = branchInput ? branchInput.value.trim() : "";
            const internalId = accountInternalIdInput ? accountInternalIdInput.value.trim() : "";
            const tariffId = accountTariffSelect ? accountTariffSelect.value.trim() : "";

            if (!/^\d{4}$/.test(branchNumber)) {
                showActivationMessage("El número de sucursal debe tener exactamente 4 dígitos.", true);
                return;
            }
            if (!/^\d{10}$/.test(internalId)) {
                showActivationMessage("La Id. Interna debe tener exactamente 10 dígitos.", true);
                return;
            }
            if (!tariffId) {
                showActivationMessage("Selecciona una tarifa para activar la cuenta.", true);
                return;
            }

            activateAccountBtn.disabled = true;
            showActivationMessage("Procesando activación...", false);
            let activationSucceeded = false;
            try {
                const response = await fetch(activateAccountBtn.getAttribute("data-activation-url"), {
                    method: "POST",
                    credentials: "same-origin",
                    headers: getJsonHeaders(),
                    body: JSON.stringify({
                        numSucursal: branchNumber,
                        idInterno: internalId,
                        idTrfa: tariffId
                    })
                });
                const payload = await readJsonResponse(response, "El servicio devolvió una respuesta inválida.");
                if (!response.ok) {
                    throw new Error(payload.message || "No fue posible activar la cuenta.");
                }

                const result = getActivationSummary(payload);
                const accountNumAcInput = document.getElementById("accountNumAcInput");
                if (accountNumAcInput && result.accountNumber) {
                    accountNumAcInput.value = result.accountNumber;
                }
                if (result.success) {
                    activationSucceeded = true;
                    if (accountStatusBadge) {
                        accountStatusBadge.textContent = "ACTIVADO";
                    }
                }
                showActivationMessage(result.message, !result.success);
            } catch (error) {
                showActivationMessage(error.message || "No fue posible activar la cuenta.", true);
            } finally {
                if (!activationSucceeded) {
                    activateAccountBtn.disabled = false;
                }
            }
        });
    }

    function showRelationMain() {
        if (relationMainView) {
            relationMainView.classList.remove("d-none");
        }
        if (relationSavedView) {
            relationSavedView.classList.add("d-none");
        }
    }

    function showRelationSaved() {
        if (relationMainView) {
            relationMainView.classList.add("d-none");
        }
        if (relationSavedView) {
            relationSavedView.classList.remove("d-none");
        }
    }

    function getMainRelationTypeControl() {
        if (!relationFormsContainer) {
            return null;
        }
        return relationFormsContainer.querySelector("[data-rel-tipo]");
    }

    function normalizeRelationType(value) {
        return (value || "").trim().toUpperCase().replace(/\s+/g, " ");
    }

    function getSelectedRelationType(relationTypeControl) {
        if (!relationTypeControl) {
            return "";
        }
        const selectedOption = relationTypeControl.options[relationTypeControl.selectedIndex];
        const optionValue = selectedOption ? selectedOption.value : "";
        const optionText = selectedOption ? selectedOption.textContent : "";
        return normalizeRelationType(optionValue || optionText);
    }

    function toggleRelationTypeFields(formNode) {
        if (!formNode) {
            return;
        }
        const relationTypeControl = formNode.querySelector("[data-rel-tipo]");
        const garantiaWrap = formNode.querySelector("[data-rel-garantia-wrap]");
        const rznCambioWrap = formNode.querySelector("[data-rel-rzn-cambio-wrap]");
        const porcentajeWrap = formNode.querySelector("[data-rel-porcentaje-wrap]");
        const beneficiarioWrap = formNode.querySelector("[data-rel-beneficiario-wrap]");
        const parentescoWrap = formNode.querySelector("[data-rel-parentesco-wrap]");
        const contactoWrap = formNode.querySelector("[data-rel-contacto-wrap]");
        const selectedType = getSelectedRelationType(relationTypeControl);
        const isBeneficiario = selectedType === "BENEFICIARIO";
        const hideGarantia = selectedType === "TITULAR" || selectedType === "AUTORIZADO" || selectedType === "BENEFICIARIO";
        const hideRznCambio = isBeneficiario;
        const hidePorcentaje = selectedType === "TITULAR" || selectedType === "AUTORIZADO" || selectedType === "AVAL";

        if (garantiaWrap) {
            garantiaWrap.classList.toggle("d-none", hideGarantia);
        }
        if (rznCambioWrap) {
            rznCambioWrap.classList.toggle("d-none", hideRznCambio);
        }
        if (porcentajeWrap) {
            porcentajeWrap.classList.toggle("d-none", hidePorcentaje);
        }
        if (beneficiarioWrap) {
            beneficiarioWrap.classList.toggle("d-none", !isBeneficiario);
        }
        if (parentescoWrap) {
            parentescoWrap.classList.toggle("d-none", !isBeneficiario);
        }
        if (contactoWrap) {
            contactoWrap.classList.toggle("d-none", !isBeneficiario);
        }
    }

    function bindRelationTypeToggle(formNode) {
        if (!formNode) {
            return;
        }
        const relationTypeControl = formNode.querySelector("[data-rel-tipo]");
        if (!relationTypeControl) {
            return;
        }
        if (!relationTypeControl.hasAttribute("data-rel-toggle-bound")) {
            relationTypeControl.addEventListener("change", function () {
                toggleRelationTypeFields(formNode);
            });
            relationTypeControl.setAttribute("data-rel-toggle-bound", "1");
        }
        toggleRelationTypeFields(formNode);
    }

    function clearRelationFormValues(formNode) {
        if (!formNode) {
            return;
        }
        formNode.querySelectorAll("input").forEach(function (input) {
            input.value = "";
        });
        formNode.querySelectorAll("select").forEach(function (select) {
            select.selectedIndex = 0;
        });
        bindRelationTypeToggle(formNode);
    }

    if (relationFormsContainer) {
        relationFormsContainer.querySelectorAll(".relation-form-item").forEach(function (formNode) {
            bindRelationTypeToggle(formNode);
        });
    }

    if (relationNewBtn && relationFormsContainer) {
        relationNewBtn.addEventListener("click", function () {
            const baseForm = relationFormsContainer.querySelector(".relation-form-item");
            if (!baseForm) {
                return;
            }

            const newForm = baseForm.cloneNode(true);
            clearRelationFormValues(newForm);
            relationFormsContainer.appendChild(newForm);
        });
    }

    if (relationSaveBtn) {
        relationSaveBtn.addEventListener("click", function () {
            const relTipoRelacion = getMainRelationTypeControl();
            const tipoRel = relTipoRelacion && relTipoRelacion.value ? relTipoRelacion.value : "BENEFICIARIO";
            const idOficial = "E1662170";
            const nombre = "JOSE MANUEL GARCIA GARCIA";

            if (savedTipoRelacion) {
                savedTipoRelacion.value = tipoRel;
            }
            if (relationSavedBody) {
                // Build rows with textContent to avoid injecting untrusted HTML from form values.
                relationSavedBody.textContent = "";
                const rows = [
                    ["TITULAR", "1", "GRGRMN81120918", "GABRIEL MAURICIO PAZ SANTA ANA"],
                    [tipoRel, "1", idOficial, nombre]
                ];
                rows.forEach(function (cells) {
                    const tr = document.createElement("tr");
                    cells.forEach(function (cellValue) {
                        const td = document.createElement("td");
                        td.textContent = cellValue == null ? "" : String(cellValue);
                        tr.appendChild(td);
                    });
                    relationSavedBody.appendChild(tr);
                });
            }

            showRelationSaved();
        });
    }

    if (relationAddBtn) {
        relationAddBtn.addEventListener("click", function () {
            showRelationMain();
        });
    }

    if (window.TableRowSelection) {
        window.TableRowSelection.initTables("table.click-select-table");
    }

    if (!menuItems.length || !panels.length) {
        return;
    }

    menuItems.forEach(function (item) {
        item.addEventListener("click", function (event) {
            event.preventDefault();
            const target = item.getAttribute("data-panel-target");
            if (!target) {
                return;
            }

            menuItems.forEach(function (menu) {
                menu.classList.remove("active");
            });
            item.classList.add("active");

            panels.forEach(function (panel) {
                panel.classList.add("d-none");
            });

            const activePanel = document.getElementById(target);
            if (activePanel) {
                activePanel.classList.remove("d-none");
            }

            if (target === "panel-relacionar-personas") {
                showRelationMain();
            }
        });
    });
})();