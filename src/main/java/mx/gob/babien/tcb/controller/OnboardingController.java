package mx.gob.babien.tcb.controller;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.List;
import java.util.Map;
import mx.gob.babien.tcb.catalog.CountryCatalog;
import mx.gob.babien.tcb.catalog.FiscalRegimeCatalog;
import mx.gob.babien.tcb.dto.request.ClienteLookupFormDto;
import mx.gob.babien.tcb.dto.request.AltaClienteRequestDto;
import mx.gob.babien.tcb.exception.BadRequestException;
import mx.gob.babien.tcb.model.CurpData;
import mx.gob.babien.tcb.util.CurpUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.WebDataBinder;

@Controller
public class OnboardingController {
    private static final String ONBOARDING_BASE_PATH = "/onboarding";
    private static final int TOTAL_STEPS = 5;
    private static final int FIRST_STEP = 1;
    private static final int DOCUMENTS_STEP = 3;
    private static final int ACCOUNT_ACTIVATION_STEP = 5;
    private static final String DEFAULT_DOM_REG_OCUPACION = "1";
    private static final String REDIRECT_ONBOARDING_FIRST_STEP = "redirect:" + ONBOARDING_BASE_PATH + "/1";
    private static final String REDIRECT_DOCUMENTS_STEP = "redirect:" + ONBOARDING_BASE_PATH + "/" + DOCUMENTS_STEP;
    private static final String VIEW_ONBOARDING = "onboarding";
    private static final String ALTA_CLIENTE_TOKEN_SESSION_KEY = "altaClienteSubmissionToken";
    private static final List<String> STEP_LABELS = List.of(
            "Datos Cliente",
            "PLD",
            "Documentos",
            "Perfil",
            "Imprimir"
    );

    private final CurpUtils curpUtils;
    private final AccountActivationLookupFacade accountActivationLookupFacade;
    private final OnboardingSubmissionTokenManager submissionTokenManager;
    @Value("${app.onboarding.alta-cliente.id-usuario:N166Q014}")
    private String idUsuarioDefault;

    public OnboardingController(
            CurpUtils curpUtils,
            AccountActivationLookupFacade accountActivationLookupFacade,
            OnboardingSubmissionTokenManager submissionTokenManager
    ) {
        this.curpUtils = curpUtils;
        this.accountActivationLookupFacade = accountActivationLookupFacade;
        this.submissionTokenManager = submissionTokenManager;
    }

    @InitBinder("clienteLookupForm")
    void bindClienteLookupForm(WebDataBinder binder) {
        binder.setAllowedFields("idCte", "tipo");
    }

    @ModelAttribute("clienteLookupForm")
    ClienteLookupFormDto clienteLookupForm() {
        return new ClienteLookupFormDto();
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/login";
    }

    @GetMapping(ONBOARDING_BASE_PATH + "/{step}")
    public String onboarding(
            @PathVariable int step,
            @RequestParam(name = "curp", required = false) String curp,
            HttpServletRequest request,
            Model model
    ) {
        if (isStepOutOfRange(step)) {
            return REDIRECT_ONBOARDING_FIRST_STEP;
        }

        addOnboardingModelAttributes(step, model);
        addCurpModelAttributes(curp, model);
        model.addAttribute("cliente", buildClienteForOnboarding());
        model.addAttribute(
                "altaClienteSubmissionToken",
                submissionTokenManager.ensureToken(request.getSession(true), ALTA_CLIENTE_TOKEN_SESSION_KEY)
        );
        model.addAttribute("autoLookupClient", false);
        String automaticLookupId = "";
        AccountActivationLookupResult accountActivationResult =
                accountActivationLookupFacade.initialState(AccountActivationLookupHelper.DEFAULT_ACCOUNT_TYPE);
        if (step == ACCOUNT_ACTIVATION_STEP) {
            HttpSession session = request.getSession(false);
            Object storedIdCliente = session == null
                    ? null
                    : session.getAttribute(OnboardingAltaClienteFormController.ID_CLIENTE_ALTA_SESSION_KEY);
            if (storedIdCliente instanceof String idCliente && !idCliente.isBlank()) {
                automaticLookupId = idCliente;
                model.addAttribute("autoLookupClient", true);
            }
        }
        addAccountActivationModel(model, accountActivationResult);
        if (!automaticLookupId.isBlank()) {
            model.addAttribute("accountIdInterna", automaticLookupId);
        }
        return VIEW_ONBOARDING;
    }

    @GetMapping(ONBOARDING_BASE_PATH + "/documentos")
    public String documentos() {
        return REDIRECT_DOCUMENTS_STEP;
    }

    @PostMapping(ONBOARDING_BASE_PATH + "/5/buscar")
    public String buscarClienteOnboardingStepFive(
            @Valid @ModelAttribute("clienteLookupForm") ClienteLookupFormDto lookupForm,
            BindingResult bindingResult,
            HttpServletRequest request,
            Model model
    ) {
        addOnboardingModelAttributes(ACCOUNT_ACTIVATION_STEP, model);
        addCurpModelAttributes(null, model);
        model.addAttribute("cliente", buildClienteForOnboarding());
        model.addAttribute(
                "altaClienteSubmissionToken",
                submissionTokenManager.ensureToken(request.getSession(true), ALTA_CLIENTE_TOKEN_SESSION_KEY)
        );
        model.addAttribute("autoLookupClient", false);

        if (bindingResult.hasErrors()) {
            addAccountActivationModel(
                    model,
                    accountActivationLookupFacade.invalidInput(
                            AccountActivationLookupHelper.DEFAULT_ACCOUNT_TYPE,
                            "La Id. Interna contiene datos inválidos."
                    )
            );
            return VIEW_ONBOARDING;
        }

        addAccountActivationModel(model, accountActivationLookupFacade.lookup(lookupForm.getTipo(), lookupForm.getIdCte()));
        return VIEW_ONBOARDING;
    }

    @PostMapping(ONBOARDING_BASE_PATH + "/5/seleccionar")
    @ResponseBody
    public ResponseEntity<Map<String, String>> seleccionarClienteParaAltaCuenta(
            @Valid @ModelAttribute("clienteLookupForm") ClienteLookupFormDto lookupForm,
            BindingResult bindingResult,
            HttpServletRequest request
    ) {
        String idCliente = lookupForm.getIdCte() == null ? "" : lookupForm.getIdCte().trim();
        if (bindingResult.hasErrors() || idCliente.isBlank()) {
            String message = bindingResult.getFieldErrors().stream()
                    .findFirst()
                    .map(error -> error.getDefaultMessage() == null
                            ? "La Id. Interna seleccionada no es válida."
                            : error.getDefaultMessage())
                    .orElse("La Id. Interna seleccionada no es válida.");
            return ResponseEntity.badRequest().body(Map.of("message", message));
        }

        request.getSession(true).setAttribute(
                OnboardingAltaClienteFormController.ID_CLIENTE_ALTA_SESSION_KEY,
                idCliente
        );
        return ResponseEntity.ok(Map.of("redirectUrl", ONBOARDING_BASE_PATH + "/" + ACCOUNT_ACTIVATION_STEP));
    }

    private void addOnboardingModelAttributes(int step, Model model) {
        model.addAttribute("step", step);
        model.addAttribute("totalSteps", TOTAL_STEPS);
        model.addAttribute("progress", Math.round((step * 100.0f) / TOTAL_STEPS));
        model.addAttribute("stepLabels", STEP_LABELS);
        model.addAttribute("catalogoPaises", CountryCatalog.countries());
        model.addAttribute("catalogoRegimenFiscal", FiscalRegimeCatalog.fiscalRegimes());
        model.addAttribute("hasPrevious", step > FIRST_STEP);
        model.addAttribute("hasNext", step < TOTAL_STEPS);
        model.addAttribute("previousStep", Math.max(step - 1, FIRST_STEP));
        model.addAttribute("nextStep", Math.min(step + 1, TOTAL_STEPS));
    }

    private void addCurpModelAttributes(String curp, Model model) {
        if (curp == null || curp.trim().isEmpty()) {
            setCurpDataModel(model, new CurpData("", "", "", "", ""));
            return;
        }

        try {
            setCurpDataModel(model, curpUtils.extractCurpData(curp));
        } catch (BadRequestException exception) {
            model.addAttribute("curpError", exception.getMessage());
            setCurpDataModel(model, new CurpData("", "", "", "", ""));
        }
    }

    private boolean isStepOutOfRange(int step) {
        return step < FIRST_STEP || step > TOTAL_STEPS;
    }

    private AltaClienteRequestDto buildClienteForOnboarding() {
        AltaClienteRequestDto request = new AltaClienteRequestDto();
        request.setIdUsuario(idUsuarioDefault);
        request.setDomRegOcupacion(DEFAULT_DOM_REG_OCUPACION);
        return request;
    }

    private void setCurpDataModel(Model model, CurpData curpData) {
        model.addAttribute("curp", curpData.curp());
        model.addAttribute("generoCurp", curpData.genero());
        model.addAttribute("fechaNacimientoCurp", curpData.fechaNacimiento());
        model.addAttribute("entidadFederativaCurp", curpData.entidadFederativa());
        model.addAttribute("paisCurp", curpData.pais());
    }

    private void addAccountActivationModel(Model model, AccountActivationLookupResult result) {
        model.addAttribute("tipoCuenta", result.tipoCuenta());
        model.addAttribute("accountIdInterna", result.idInterna());
        model.addAttribute("accountTitular", result.titular());
        model.addAttribute("accountCurp", result.curp());
        model.addAttribute("accountFecha", result.fecha());
        model.addAttribute("accountClientLookupMessage", result.message());
        model.addAttribute("accountLookupError", result.hasError());
    }

}
