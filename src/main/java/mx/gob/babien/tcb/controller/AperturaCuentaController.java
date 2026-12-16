package mx.gob.babien.tcb.controller;

import jakarta.validation.Valid;
import mx.gob.babien.tcb.dto.request.AccountClientLookupRequestDto;
import mx.gob.babien.tcb.dto.request.AccountActivationRequestDto;
import mx.gob.babien.tcb.dto.request.ClienteLookupFormDto;
import mx.gob.babien.tcb.dto.response.AccountActivationResponseDto;
import mx.gob.babien.tcb.service.AccountActivationService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;

@Controller
public class AperturaCuentaController {
    private static final String APERTURA_CUENTA_PATH = "/onboarding/apertura-cuenta";
    private static final String REDIRECT_APERTURA_CUENTA_DETALLE = "redirect:" + APERTURA_CUENTA_PATH + "/detalle";
    private static final String VIEW_APERTURA_CUENTA_DETALLE = "apertura-cuenta-detalle";

    private final AccountActivationLookupFacade accountActivationLookupFacade;
    private final AccountActivationService accountActivationService;

    public AperturaCuentaController(
            AccountActivationLookupFacade accountActivationLookupFacade,
            AccountActivationService accountActivationService
    ) {
        this.accountActivationLookupFacade = accountActivationLookupFacade;
        this.accountActivationService = accountActivationService;
    }

    @InitBinder("clienteLookupForm")
    void bindClienteLookupForm(WebDataBinder binder) {
        binder.setAllowedFields("idCte", "tipo");
    }

    @ModelAttribute("clienteLookupForm")
    ClienteLookupFormDto clienteLookupForm() {
        return new ClienteLookupFormDto();
    }

    @GetMapping(APERTURA_CUENTA_PATH)
    public String aperturaCuenta() {
        return REDIRECT_APERTURA_CUENTA_DETALLE;
    }

    @GetMapping(APERTURA_CUENTA_PATH + "/detalle")
    public String aperturaCuentaDetalle(
            @RequestParam(name = "tipo", defaultValue = AccountActivationLookupHelper.DEFAULT_ACCOUNT_TYPE) String tipo,
            Model model
    ) {
        addDetalleModel(model, accountActivationLookupFacade.initialState(tipo));
        return VIEW_APERTURA_CUENTA_DETALLE;
    }

    @PostMapping(APERTURA_CUENTA_PATH + "/detalle/buscar")
    public String buscarClienteDetalle(
            @Valid @ModelAttribute("clienteLookupForm") ClienteLookupFormDto lookupForm,
            BindingResult bindingResult,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            addDetalleModel(
                    model,
                    accountActivationLookupFacade.invalidInput(
                            AccountActivationLookupHelper.DEFAULT_ACCOUNT_TYPE,
                            "La Id. Interna contiene datos inválidos."
                    )
            );
            return VIEW_APERTURA_CUENTA_DETALLE;
        }

        addDetalleModel(model, accountActivationLookupFacade.lookup(lookupForm.getTipo(), lookupForm.getIdCte()));
        return VIEW_APERTURA_CUENTA_DETALLE;
    }

    @PostMapping(
            value = APERTURA_CUENTA_PATH + "/detalle/buscar-async",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseBody
    public ResponseEntity<AccountActivationLookupResult> buscarClienteDetalleAsync(
            @Valid @RequestBody AccountClientLookupRequestDto lookupRequest
    ) {
        return ResponseEntity.ok(
                accountActivationLookupFacade.lookup(lookupRequest.tipo(), lookupRequest.idCte())
        );
    }

    @PostMapping(
            value = APERTURA_CUENTA_PATH + "/activar",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @ResponseBody
    public ResponseEntity<AccountActivationResponseDto> activarCuenta(
            @Valid @RequestBody AccountActivationRequestDto request
    ) {
        return ResponseEntity.ok(accountActivationService.activateAccount(request));
    }

    private void addDetalleModel(Model model, AccountActivationLookupResult result) {
        model.addAttribute("tipoCuenta", result.tipoCuenta());
        model.addAttribute("accountIdInterna", result.idInterna());
        model.addAttribute("accountTitular", result.titular());
        model.addAttribute("accountCurp", result.curp());
        model.addAttribute("accountFecha", result.fecha());
        model.addAttribute("accountClientLookupMessage", result.message());
        model.addAttribute("accountLookupError", result.hasError());
    }

}
