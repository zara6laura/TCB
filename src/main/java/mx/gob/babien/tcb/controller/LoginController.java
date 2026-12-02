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

    @Value("${server.servlet.session.timeout:5m}")
    private Duration configuredSessionTimeout;

    @Value("${urlPages.Login.redirect.urlPostUserSuccess:/onboarding/1}")
    private String postUserSuccessRedirect;

    public LoginController(LoginService loginService, LoginCredentialVault credentialVault) {
        this.loginService = loginService;
        this.credentialVault = credentialVault;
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
            model.addAttribute("error", "Tu sesión se cerró automáticamente por inactividad.");
            model.addAttribute("errorTitulo", "Sesión expirada");
            model.addAttribute("errorIcono", "bi-clock-history");
            model.addAttribute("errorCategoria", "seguridad");
        } else if (sessionError != null && !sessionError.isBlank()) {
            model.addAttribute("error", "Tu sesión finalizó. Inicia sesión nuevamente.");
            model.addAttribute("errorTitulo", "Sesión finalizada");
            model.addAttribute("errorIcono", "bi-shield-lock-fill");
            model.addAttribute("errorCategoria", "seguridad");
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
                model.addAttribute("error", validationError);
                model.addAttribute("errorTitulo", "Error de validación");
                model.addAttribute("errorCategoria", "parametros");
                model.addAttribute("errorIcono", "bi-exclamation-circle-fill");
                return "login";
            }

            String usuario = loginForm.getUsuario().trim();
            String contrasenia = loginForm.getContrasenia();
            LoginResponseDssDto response = loginService.consumirPerfilesUsuario(usuario, contrasenia);

            if (isErrorResponse(response)) {
                model.addAttribute("error", safeMessage(response.getMensaje(), "No fue posible autenticar tus credenciales."));
                model.addAttribute("errorTitulo", "Error de autenticación");
                model.addAttribute("errorCategoria", "logica");
                model.addAttribute("errorIcono", "bi-exclamation-triangle-fill");
                return "login";
            }

            LoginRespuestaDssDto respuesta = response.getRespuesta();
            LoginDatosDssDto datos = respuesta == null ? null : respuesta.getDatos();
            if (respuesta == null || datos == null || datos.getPerfil() == null || datos.getPerfil().isEmpty()) {
                model.addAttribute("error", "La respuesta del servicio no contiene perfiles para este usuario.");
                model.addAttribute("errorTitulo", "Datos incompletos");
                model.addAttribute("errorCategoria", "datos");
                model.addAttribute("errorIcono", "bi-database-exclamation");
                return "login";
            }

            HttpSession session = request.getSession();
            session.setMaxInactiveInterval(resolveSessionMaxInactiveSeconds());
            session.setAttribute("usuario", usuario);
            session.setAttribute(CREDENTIAL_REF_SESSION_KEY, credentialVault.store(usuario, contrasenia));
            session.setAttribute("expediente", String.valueOf(respuesta.getExpediente()));
            session.setAttribute("evaluado", String.valueOf(respuesta.getExpediente()));
            session.setAttribute("perfiles", datos.getPerfil());

            LOGGER.info("Login exitoso para usuario: {}", usuario);
            return "redirect:/usuario";
        } catch (LoginException exception) {
            model.addAttribute("error", safeMessage(exception.getMensajeUsuario(), "Las credenciales no son válidas."));
            model.addAttribute("errorTitulo", "Error de validación");
            model.addAttribute("errorCategoria", "parametros");
            model.addAttribute("errorIcono", "bi-exclamation-circle-fill");
            return "login";
        } catch (ServiceIntegrationException exception) {
            model.addAttribute("error", "El servicio de autenticación no está disponible. Intenta más tarde.");
            model.addAttribute("errorTitulo", "Error de servicio");
            model.addAttribute("errorCategoria", "comunicacion");
            model.addAttribute("errorIcono", "bi-wifi-off");
            return "login";
        }
    }

    @GetMapping("${urlPages.Login.views.urlViewUser:/usuario}")
    public String mostrarMenu(HttpServletRequest request) {
        String usuario = (String) request.getSession().getAttribute("usuario");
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
            session.invalidate();
            return "redirect:/login?sessionError=SESION_EXPIRADA";
        }

        try {
            if (bindingResult.hasErrors()) {
                model.addAttribute("error", "Debes seleccionar un perfil válido.");
                model.addAttribute("errorTitulo", "Perfil inválido");
                model.addAttribute("errorCategoria", "parametros");
                model.addAttribute("errorIcono", "bi-person-exclamation");
                return "menu";
            }
            Integer perfil = perfilSelectionForm.getPerfil();
            LoginResponseDssDto response = loginService.consumirPerfilesMenu(perfil, credentials.usuario(), credentials.contrasenia());
            if (isErrorResponse(response)) {
                model.addAttribute("error", safeMessage(response.getMensaje(), "No fue posible cargar el menú para el perfil seleccionado."));
                model.addAttribute("errorTitulo", "Error de perfil");
                model.addAttribute("errorCategoria", "logica");
                model.addAttribute("errorIcono", "bi-exclamation-triangle-fill");
                return "menu";
            }
            session.setAttribute("perfilSeleccionado", perfil);
            if (response.getRespuesta() != null && response.getRespuesta().getDatos() != null) {
                session.setAttribute("menu", response.getRespuesta().getDatos().getCierreSesion());
            }
            return "redirect:" + postUserSuccessRedirect;
        } catch (LoginException exception) {
            model.addAttribute("error", safeMessage(exception.getMensajeUsuario(), "Debes seleccionar un perfil válido."));
            model.addAttribute("errorTitulo", "Perfil inválido");
            model.addAttribute("errorCategoria", "parametros");
            model.addAttribute("errorIcono", "bi-person-exclamation");
            return "menu";
        } catch (ServiceIntegrationException exception) {
            credentialVault.invalidate(credentialRef);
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
}
