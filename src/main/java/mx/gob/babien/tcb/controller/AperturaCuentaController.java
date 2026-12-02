package mx.gob.babien.tcb.controller;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import mx.gob.babien.tcb.dto.request.ClienteLookupFormDto;
import mx.gob.babien.tcb.dto.request.ClienteBusquedaRequestDto;
import mx.gob.babien.tcb.dto.response.ClienteBusquedaResponseDto;
import mx.gob.babien.tcb.dto.response.ClienteEncontradoDto;
import mx.gob.babien.tcb.exception.BadRequestException;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.service.ClienteBusquedaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;

@Controller
public class AperturaCuentaController {
    private static final String APERTURA_CUENTA_PATH = "/onboarding/apertura-cuenta";
    private static final String REDIRECT_APERTURA_CUENTA_DETALLE = "redirect:" + APERTURA_CUENTA_PATH + "/detalle";
    private static final String VIEW_APERTURA_CUENTA_DETALLE = "apertura-cuenta-detalle";
    private static final String DEFAULT_ACCOUNT_TYPE = "CUENTA AHORRO TRADICIONAL";
    private static final DateTimeFormatter ACCOUNT_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd");
    // Restrict accepted account types to expected UI values and avoid reflecting arbitrary query input.
    private static final Set<String> ALLOWED_ACCOUNT_TYPES = Set.of(
            "CUENTA FÁCIL BIENESTAR",
            "CUENTA AHORRO TRADICIONAL",
            "CUENTA AHORRO INFONAVIT",
            "DEBICUENTA CON INTERESES",
            "CUENTA OPERATIVA AHORRO INFANTIL",
            "NOMINA BASICA BIENESTAR",
            "DEBICUENTA BASICA"
    );

    private final ClienteBusquedaService clienteBusquedaService;

    public AperturaCuentaController(ClienteBusquedaService clienteBusquedaService) {
        this.clienteBusquedaService = clienteBusquedaService;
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
            @RequestParam(name = "tipo", defaultValue = DEFAULT_ACCOUNT_TYPE) String tipo,
            Model model
    ) {
        addDetalleModel(
                model,
                resolveAllowedAccountType(tipo),
                "",
                "",
                "",
                getTodayDate(),
                "",
                false
        );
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
                    DEFAULT_ACCOUNT_TYPE,
                    "",
                    "",
                    "",
                    getTodayDate(),
                    "La Id. Interna contiene datos inválidos.",
                    true
            );
            return VIEW_APERTURA_CUENTA_DETALLE;
        }

        String resolvedTipoCuenta = resolveAllowedAccountType(lookupForm.getTipo());
        String normalizedIdCte = normalizeValue(lookupForm.getIdCte());
        String todayDate = getTodayDate();

        if (normalizedIdCte.isBlank()) {
            addDetalleModel(
                    model,
                    resolvedTipoCuenta,
                    "",
                    "",
                    "",
                    todayDate,
                    "Captura la Id. Interna para buscar al cliente.",
                    true
            );
            return VIEW_APERTURA_CUENTA_DETALLE;
        }

        try {
            ClienteBusquedaResponseDto response = clienteBusquedaService.buscarCliente(buildBuscarClienteRequest(normalizedIdCte));
            List<ClienteEncontradoDto> clientes = response == null || response.getClientes() == null
                    ? List.of()
                    : response.getClientes();
            if (clientes.isEmpty()) {
                addDetalleModel(
                        model,
                        resolvedTipoCuenta,
                        normalizedIdCte,
                        "",
                        "",
                        todayDate,
                        "No se encontraron datos para la Id. Interna capturada.",
                        true
                );
                return VIEW_APERTURA_CUENTA_DETALLE;
            }
            ClienteEncontradoDto cliente = clientes.get(0);
            addDetalleModel(
                    model,
                    resolvedTipoCuenta,
                    normalizedIdCte,
                    buildTitular(cliente),
                    normalizeValue(cliente.getCurp()),
                    resolveFecha(cliente, todayDate),
                    "Datos del cliente cargados.",
                    false
            );
        } catch (BadRequestException exception) {
            addDetalleModel(
                    model,
                    resolvedTipoCuenta,
                    normalizedIdCte,
                    "",
                    "",
                    todayDate,
                    normalizeValue(exception.getMessage()).isBlank()
                            ? "No fue posible consultar el cliente."
                            : normalizeValue(exception.getMessage()),
                    true
            );
        } catch (ServiceIntegrationException exception) {
            addDetalleModel(
                    model,
                    resolvedTipoCuenta,
                    normalizedIdCte,
                    "",
                    "",
                    todayDate,
                    "No fue posible consultar el cliente.",
                    true
            );
        }

        return VIEW_APERTURA_CUENTA_DETALLE;
    }

    private String resolveAllowedAccountType(String rawType) {
        if (rawType == null || rawType.isBlank()) {
            return DEFAULT_ACCOUNT_TYPE;
        }
        String normalizedType = rawType.trim();
        return ALLOWED_ACCOUNT_TYPES.contains(normalizedType) ? normalizedType : DEFAULT_ACCOUNT_TYPE;
    }

    private String getTodayDate() {
        return LocalDate.now().format(ACCOUNT_DATE_FORMATTER);
    }

    private void addDetalleModel(
            Model model,
            String tipoCuenta,
            String idInterna,
            String titular,
            String curp,
            String fecha,
            String message,
            boolean hasError
    ) {
        model.addAttribute("tipoCuenta", tipoCuenta);
        model.addAttribute("accountIdInterna", idInterna);
        model.addAttribute("accountTitular", titular);
        model.addAttribute("accountCurp", curp);
        model.addAttribute("accountFecha", fecha);
        model.addAttribute("accountClientLookupMessage", message);
        model.addAttribute("accountLookupError", hasError);
    }

    private ClienteBusquedaRequestDto buildBuscarClienteRequest(String idCte) {
        ClienteBusquedaRequestDto request = new ClienteBusquedaRequestDto();
        request.setAccion("C");
        request.setCurp("");
        request.setNombre("");
        request.setApat("");
        request.setAmat("");
        request.setGenero("");
        request.setIndPaginacion("");
        request.setIdCte(idCte);
        return request;
    }

    private String buildTitular(ClienteEncontradoDto cliente) {
        if (cliente == null) {
            return "";
        }
        return List.of(
                normalizeValue(cliente.getNombre()),
                normalizeValue(cliente.getApePat()),
                normalizeValue(cliente.getApeMat())
        ).stream().filter(value -> !value.isBlank()).reduce((left, right) -> left + " " + right).orElse("");
    }

    private String resolveFecha(ClienteEncontradoDto cliente, String fallbackDate) {
        if (cliente == null) {
            return fallbackDate;
        }
        String fechaAlta = normalizeValue(cliente.getFechaAlta());
        return fechaAlta.isBlank() ? fallbackDate : fechaAlta;
    }

    private String normalizeValue(String value) {
        return value == null ? "" : value.trim();
    }
}
