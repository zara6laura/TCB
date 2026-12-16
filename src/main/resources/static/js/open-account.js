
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
    const activateAccountBtn = document.getElementById("activateAccountBtn");
    const accountStatusBadge = document.getElementById("accountStatusBadge");
    const accountActivationMessage = document.getElementById("accountActivationMessage");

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
        accountActivationMessage.textContent = message;
        accountActivationMessage.classList.toggle("text-danger", isError);
        accountActivationMessage.classList.toggle("text-success", !isError);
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
            const internalIdInput = document.getElementById("accountInternalIdInput");
            const branchNumber = branchInput ? branchInput.value.trim() : "";
            const internalId = internalIdInput ? internalIdInput.value.trim() : "";
            const tariffId = accountTariffSelect ? accountTariffSelect.value.trim() : "";

            if (!branchNumber || !internalId || !tariffId) {
                showActivationMessage("Captura el número de sucursal, la Id. Interna y la tarifa.", true);
                return;
            }

            const csrfConfig = window.__SESSION_FLOW_CONFIG || {};
            const csrfInput = document.querySelector('input[name="_csrf"]');
            const csrfToken = csrfConfig.csrfToken || (csrfInput ? csrfInput.value : "");
            const headers = {"Content-Type": "application/json"};
            if (csrfConfig.csrfHeader && csrfToken) {
                headers[csrfConfig.csrfHeader] = csrfToken;
            }

            activateAccountBtn.disabled = true;
            showActivationMessage("Procesando activación...", false);
            let activationSucceeded = false;
            try {
                const response = await fetch(activateAccountBtn.getAttribute("data-activation-url"), {
                    method: "POST",
                    credentials: "same-origin",
                    headers: headers,
                    body: JSON.stringify({
                        numSucursal: branchNumber,
                        idInterno: internalId,
                        idTrfa: tariffId
                    })
                });
                const responseText = await response.text();
                let payload = {};
                if (responseText.trim()) {
                    try {
                        payload = JSON.parse(responseText);
                    } catch (error) {
                        throw new Error("El servicio devolvió una respuesta inválida.");
                    }
                }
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