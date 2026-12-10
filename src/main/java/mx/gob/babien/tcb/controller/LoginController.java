package mx.gob.babien.tcb.controller;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Duration;
import java.util.Locale;
import mx.gob.babien.tcb.dto.login.LoginDatosDssDto;
import mx.gob.babien.tcb.dto.login.LoginResponseDssDto;
import mx.gob.babien.tcb.dto.login.LoginRespuestaDssDto;
import mx.gob.babien.tcb.dto.request.LoginFormDto;
import mx.gob.babien.tcb.dto.request.PerfilSelectionFormDto;
import mx.gob.babien.tcb.exception.LoginException;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.security.LoginCredentialVault;
import mx.gob.babien.tcb.service.LoginService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;

@Controller
public class LoginController {
    private static final Logger LOGGER = LoggerFactory.getLogger(LoginController.class);
    private static final String CREDENTIAL_REF_SESSION_KEY = "authCredentialRef";

    private final LoginService loginService;
    private final LoginCredentialVault credentialVault;
    private final Duration configuredSessionTimeout;
    private final String postUserSuccessRedirect;

    public LoginController(
            LoginService loginService,
            LoginCredentialVault credentialVault,
            @Value("${server.servlet.session.timeout:5m}") Duration configuredSessionTimeout,
            @Value("${urlPages.Login.redirect.urlPostUserSuccess:/onboarding/1}") String postUserSuccessRedirect
    ) {
        this.loginService = loginService;
        this.credentialVault = credentialVault;
        this.configuredSessionTimeout = configuredSessionTimeout;
        this.postUserSuccessRedirect = postUserSuccessRedirect;
    }

    @InitBinder("loginForm")
    void bindLoginForm(WebDataBinder binder) {
        binder.setAllowedFields("usuario", "contrasenia");
    }

    @InitBinder("perfilSelectionForm")
    void bindPerfilSelectionForm(WebDataBinder binder) {
        binder.setAllowedFields("perfil");
    }

    @ModelAttribute("loginForm")
    LoginFormDto loginForm() {
        return new LoginFormDto();
    }

    @ModelAttribute("perfilSelectionForm")
    PerfilSelectionFormDto perfilSelectionForm() {
        return new PerfilSelectionFormDto();
    }

    @GetMapping("${urlPages.Login.views.urlViewLogin:/login}")
    public String mostrarLogin(
            @RequestParam(required = false) Integer timeout,
            @RequestParam(required = false) String sessionError,
            Model model
    ) {
        if (Integer.valueOf(1).equals(timeout)) {
            applyError(
                    model,
                    "Tu sesión se cerró automáticamente por inactividad.",
                    "Sesión expirada",
                    "bi-clock-history",
                    "seguridad"
            );
        } else if (sessionError != null && !sessionError.isBlank()) {
            applyError(
                    model,
                    "Tu sesión finalizó. Inicia sesión nuevamente.",
                    "Sesión finalizada",
                    "bi-shield-lock-fill",
                    "seguridad"
            );
        }
        return "login";
    }

    @PostMapping("${urlPages.Login.post.urlPostLogin:/login/validar}")
    public String validarLogin(
            @Valid @ModelAttribute("loginForm") LoginFormDto loginForm,
            BindingResult bindingResult,
            HttpServletRequest request,
            Model model
    ) {
        try {
            if (bindingResult.hasErrors()) {
                String validationError = bindingResult.getFieldErrors().stream()
                        .findFirst()
                        .map(error -> error.getDefaultMessage() == null ? "Solicitud inválida." : error.getDefaultMessage())
                        .orElse("Solicitud inválida.");
                applyError(model, validationError, "Error de validación", "bi-exclamation-circle-fill", "parametros");
                return "login";
            }

            String usuario = loginForm.getUsuario().trim();
            String contrasenia = loginForm.getContrasenia();
            LoginResponseDssDto response = loginService.consumirPerfilesUsuario(usuario, contrasenia);

            if (isErrorResponse(response)) {
                applyError(
                        model,
                        safeMessage(response.getMensaje(), "No fue posible autenticar tus credenciales."),
                        "Error de autenticación",
                        "bi-exclamation-triangle-fill",
                        "logica"
                );
                return "login";
            }

            LoginRespuestaDssDto respuesta = response.getRespuesta();
            LoginDatosDssDto datos = respuesta == null ? null : respuesta.getDatos();
            if (respuesta == null || datos == null || datos.getPerfil() == null || datos.getPerfil().isEmpty()) {
                applyError(
                        model,
                        "La respuesta del servicio no contiene perfiles para este usuario.",
                        "Datos incompletos",
                        "bi-database-exclamation",
                        "datos"
                );
                return "login";
            }

            HttpSession session = request.getSession();
            session.setMaxInactiveInterval(resolveSessionMaxInactiveSeconds());
            session.setAttribute("usuario", usuario);
            session.setAttribute(CREDENTIAL_REF_SESSION_KEY, credentialVault.store(usuario, contrasenia));
            session.setAttribute("expediente", String.valueOf(respuesta.getExpediente()));
            session.setAttribute("evaluado", String.valueOf(respuesta.getExpediente()));
            session.setAttribute("perfiles", datos.getPerfil());
            establishAuthenticatedPrincipal(usuario, session);

            LOGGER.info("Login exitoso para usuario: {}", usuario);
            return "redirect:/usuario";
        } catch (LoginException exception) {
            applyError(
                    model,
                    safeMessage(exception.getMensajeUsuario(), "Las credenciales no son válidas."),
                    "Error de validación",
                    "bi-exclamation-circle-fill",
                    "parametros"
            );
            return "login";
        } catch (ServiceIntegrationException exception) {
            applyError(
                    model,
                    "El servicio de autenticación no está disponible. Intenta más tarde.",
                    "Error de servicio",
                    "bi-wifi-off",
                    "comunicacion"
            );
            return "login";
        }
    }

    @GetMapping("${urlPages.Login.views.urlViewUser:/usuario}")
    public String mostrarMenu(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String usuario = session == null ? null : (String) session.getAttribute("usuario");
        if (usuario == null || usuario.isBlank()) {
            return "redirect:/login?sessionError=SESION_EXPIRADA";
        }
        return "menu";
    }

    @PostMapping("${urlPages.Login.post.urlPostUser:/usuario}")
    public String validarMenu(
            @Valid @ModelAttribute("perfilSelectionForm") PerfilSelectionFormDto perfilSelectionForm,
            BindingResult bindingResult,
            HttpServletRequest request,
            Model model
    ) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return "redirect:/login?sessionError=SESION_EXPIRADA";
        }

        String usuario = (String) session.getAttribute("usuario");
        String credentialRef = (String) session.getAttribute(CREDENTIAL_REF_SESSION_KEY);
        LoginCredentialVault.Credentials credentials = credentialVault.resolve(credentialRef);
        if (usuario == null || credentials == null) {
            clearSecurityContext();
            session.invalidate();
            return "redirect:/login?sessionError=SESION_EXPIRADA";
        }

        try {
            if (bindingResult.hasErrors()) {
                applyError(model, "Debes seleccionar un perfil válido.", "Perfil inválido", "bi-person-exclamation", "parametros");
                return "menu";
            }
            Integer perfil = perfilSelectionForm.getPerfil();
            LoginResponseDssDto response = loginService.consumirPerfilesMenu(perfil, credentials.usuario(), credentials.contrasenia());
            if (isErrorResponse(response)) {
                applyError(
                        model,
                        safeMessage(response.getMensaje(), "No fue posible cargar el menú para el perfil seleccionado."),
                        "Error de perfil",
                        "bi-exclamation-triangle-fill",
                        "logica"
                );
                return "menu";
            }
            session.setAttribute("perfilSeleccionado", perfil);
            if (response.getRespuesta() != null && response.getRespuesta().getDatos() != null) {
                session.setAttribute("menu", response.getRespuesta().getDatos().getCierreSesion());
            }
            return "redirect:" + postUserSuccessRedirect;
        } catch (LoginException exception) {
            applyError(
                    model,
                    safeMessage(exception.getMensajeUsuario(), "Debes seleccionar un perfil válido."),
                    "Perfil inválido",
                    "bi-person-exclamation",
                    "parametros"
            );
            return "menu";
        } catch (ServiceIntegrationException exception) {
            credentialVault.invalidate(credentialRef);
            clearSecurityContext();
            session.invalidate();
            return "redirect:/login?sessionError=NETWORK_ERROR";
        }
    }

    @GetMapping("${urlPages.Login.views.urlViewLogout:/logout}")
    public String cerrarSesion(HttpServletRequest request, HttpServletResponse response) {
        cerrarSesionDssYLocal(request);
        applyLogoutResponseHardening(response);
        return "redirect:/login?sessionError=LOGOUT_MANUAL";
    }

    @PostMapping("${urlPages.Login.post.urlPostLogout:/logout}")
    @ResponseBody
    public ResponseEntity<Void> cerrarSesionInactividad(HttpServletRequest request, HttpServletResponse response) {
        cerrarSesionDssYLocal(request);
        applyLogoutResponseHardening(response);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("${urlPages.Login.post.urlPostkeepalive:/session/keepalive}")
    @ResponseBody
    public ResponseEntity<Void> extenderSesion(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("usuario") == null) {
            return ResponseEntity.status(401).build();
        }
        session.setMaxInactiveInterval(resolveSessionMaxInactiveSeconds());
        session.setAttribute("lastKeepAliveAt", System.currentTimeMillis());
        return ResponseEntity.noContent().build();
    }

    private void cerrarSesionDssYLocal(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        clearSecurityContext();
        if (session == null) {
            return;
        }
        String usuario = (String) session.getAttribute("usuario");
        String credentialRef = (String) session.getAttribute(CREDENTIAL_REF_SESSION_KEY);
        LoginCredentialVault.Credentials credentials = credentialVault.resolve(credentialRef);
        credentialVault.invalidate(credentialRef);
        session.invalidate();
        if (usuario == null || credentials == null) {
            return;
        }
        try {
            loginService.cerrarSesion(credentials.usuario(), credentials.contrasenia());
        } catch (ServiceIntegrationException | LoginException exception) {
            LOGGER.warn("No fue posible cerrar sesión en DSS para usuario {}: {}", usuario, exception.getMessage());
        }
    }

    private boolean isErrorResponse(LoginResponseDssDto response) {
        if (response == null) {
            return true;
        }
        String message = response.getMensaje();
        return message != null && message.toUpperCase(Locale.ROOT).startsWith("ERROR");
    }

    private String safeMessage(String message, String fallback) {
        return message == null || message.isBlank() ? fallback : message;
    }

    private void applyError(Model model, String message, String title, String icon, String category) {
        model.addAttribute("error", message);
        model.addAttribute("errorTitulo", title);
        model.addAttribute("errorIcono", icon);
        model.addAttribute("errorCategoria", category);
    }

    private int resolveSessionMaxInactiveSeconds() {
        long configuredSeconds = configuredSessionTimeout == null ? 300 : configuredSessionTimeout.getSeconds();
        long sanitized = Math.max(300, configuredSeconds);
        return sanitized > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) sanitized;
    }

    private void applyLogoutResponseHardening(HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);
        response.setHeader("Clear-Site-Data", "\"cache\", \"storage\"");
        response.addHeader("Set-Cookie", "JSESSIONID=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
    }

    private void establishAuthenticatedPrincipal(String usuario, HttpSession session) {
        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        usuario,
                        null,
                        AuthorityUtils.createAuthorityList("ROLE_USER")
                );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
    }

    private void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }
}
