package mx.gob.babien.tcb.controller;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import mx.gob.babien.tcb.dto.request.AltaClienteRequestDto;
import mx.gob.babien.tcb.dto.response.AltaClienteResponseDto;
import mx.gob.babien.tcb.exception.BadRequestException;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.service.AltaClienteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class OnboardingAltaClienteFormController {
    private static final Logger LOGGER = LoggerFactory.getLogger(OnboardingAltaClienteFormController.class);
    private static final String ONBOARDING_BASE_PATH = "/onboarding";
    private static final int CONFIRMATION_STEP = 4;
    private static final String REDIRECT_CONFIRMATION_STEP = "redirect:" + ONBOARDING_BASE_PATH + "/" + CONFIRMATION_STEP;
    private static final String ALTA_CLIENTE_TOKEN_SESSION_KEY = "altaClienteSubmissionToken";
    static final String ID_CLIENTE_ALTA_SESSION_KEY = "onboarding.idClienteAlta";
    private static final String GENERIC_INTEGRATION_ERROR = "No fue posible completar la operación en este momento.";

    @Value("${app.onboarding.alta-cliente.id-usuario:N166Q014}")
    private String idUsuarioDefault;

    private final AltaClienteService altaClienteService;
    private final OnboardingAltaClienteRequestNormalizer altaClienteRequestNormalizer;
    private final OnboardingSubmissionTokenManager submissionTokenManager;

    public OnboardingAltaClienteFormController(
            AltaClienteService altaClienteService,
            OnboardingAltaClienteRequestNormalizer altaClienteRequestNormalizer,
            OnboardingSubmissionTokenManager submissionTokenManager
    ) {
        this.altaClienteService = altaClienteService;
        this.altaClienteRequestNormalizer = altaClienteRequestNormalizer;
        this.submissionTokenManager = submissionTokenManager;
    }

    @PostMapping(ONBOARDING_BASE_PATH + "/altacliente")
    public String altaClienteFormSubmit(
            @Valid @ModelAttribute AltaClienteRequestDto request,
            BindingResult bindingResult,
            HttpServletRequest httpRequest,
            RedirectAttributes redirectAttributes
    ) {
        HttpSession session = httpRequest.getSession(true);
        if (!submissionTokenManager.consumeToken(
                session,
                ALTA_CLIENTE_TOKEN_SESSION_KEY,
                httpRequest.getParameter("submissionToken")
        )) {
            redirectAttributes.addFlashAttribute("altaClienteError", "El formulario ya fue procesado o expiró. Vuelve a intentarlo.");
            return REDIRECT_CONFIRMATION_STEP;
        }

        session.removeAttribute(ID_CLIENTE_ALTA_SESSION_KEY);
        if (request.getIdUsuario() == null || request.getIdUsuario().isBlank()) {
            request.setIdUsuario(idUsuarioDefault);
        }
        altaClienteRequestNormalizer.normalize(request, httpRequest);

        LOGGER.info("Solicitud recibida desde onboarding para alta de cliente");

        if (bindingResult.hasErrors()) {
            String message = bindingResult.getFieldErrors().stream()
                    .findFirst()
                    .map(error -> error.getDefaultMessage() == null ? "Solicitud inválida." : error.getDefaultMessage())
                    .orElse("Solicitud inválida.");
            LOGGER.warn("Solicitud inválida desde onboarding: {}", message);
            redirectAttributes.addFlashAttribute("altaClienteError", message);
            return REDIRECT_CONFIRMATION_STEP;
        }

        try {
            AltaClienteResponseDto response = altaClienteService.altaCliente(request);
            LOGGER.info("Alta de cliente completada correctamente");
            String idCliente = response.getIdCliente() == null ? "" : response.getIdCliente().trim();
            if (!idCliente.isBlank()) {
                session.setAttribute(ID_CLIENTE_ALTA_SESSION_KEY, idCliente);
            }
            redirectAttributes.addFlashAttribute("riesgo", response.getRiesgo());
            redirectAttributes.addFlashAttribute(
                    "altaClienteSuccess",
                    "Envío exitoso. Riesgo: " + response.getRiesgo() + " | Id. Cliente: " + idCliente
            );
        } catch (BadRequestException exception) {
            LOGGER.warn("Validación de negocio rechazada durante altaCliente: {}", exception.getMessage());
            redirectAttributes.addFlashAttribute("altaClienteError", exception.getMessage());
        } catch (ServiceIntegrationException exception) {
            LOGGER.error("Error al enviar altaCliente: {}", exception.getMessage(), exception);
            redirectAttributes.addFlashAttribute("altaClienteError", GENERIC_INTEGRATION_ERROR);
        }

        return REDIRECT_CONFIRMATION_STEP;
    }
}
