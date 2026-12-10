package mx.gob.babien.tcb.controller;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;
import mx.gob.babien.tcb.config.SecurityConfig;
import mx.gob.babien.tcb.dto.login.LoginDatosDssDto;
import mx.gob.babien.tcb.dto.login.LoginPerfilDto;
import mx.gob.babien.tcb.dto.login.LoginResponseDssDto;
import mx.gob.babien.tcb.dto.login.LoginRespuestaDssDto;
import mx.gob.babien.tcb.exception.LoginException;
import mx.gob.babien.tcb.security.LoginCredentialVault;
import mx.gob.babien.tcb.service.LoginService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(LoginController.class)
@Import({LoginCredentialVault.class, SecurityConfig.class})
class LoginControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private LoginService loginService;

    @Autowired
    private LoginCredentialVault credentialVault;

    @Test
    void shouldRenderLoginView() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void shouldLoginAndRedirectToUsuarioWhenServiceReturnsProfiles() throws Exception {
        LoginDatosDssDto datos = new LoginDatosDssDto();
        datos.setPerfil(List.of(new LoginPerfilDto(1, "CEDULAS")));
        LoginRespuestaDssDto respuesta = new LoginRespuestaDssDto();
        respuesta.setExpediente(123);
        respuesta.setDatos(datos);
        LoginResponseDssDto serviceResponse = new LoginResponseDssDto("", respuesta);
        given(loginService.consumirPerfilesUsuario(anyString(), anyString())).willReturn(serviceResponse);

        mockMvc.perform(post("/login/validar")
                        .with(csrf())
                        .param("usuario", "usuario.demo")
                        .param("contrasenia", "pass1234"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuario"));
    }

    @Test
    void shouldRenderMenuErrorWhenInvalidProfileOnPostUsuario() throws Exception {
        given(loginService.consumirPerfilesMenu(anyInt(), anyString(), anyString()))
                .willThrow(new LoginException("PERFIL_INVALIDO", "Debes seleccionar un perfil válido."));
        String credentialRef = credentialVault.store("usuario.demo", "pass1234");

        mockMvc.perform(post("/usuario")
                        .with(csrf())
                        .with(user("usuario.demo"))
                        .param("perfil", "0")
                        .sessionAttr("usuario", "usuario.demo")
                        .sessionAttr("authCredentialRef", credentialRef))
                .andExpect(status().isOk())
                .andExpect(view().name("menu"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    void shouldRedirectToOnboardingWhenProfileSelectionSucceeds() throws Exception {
        LoginDatosDssDto datos = new LoginDatosDssDto();
        LoginRespuestaDssDto respuesta = new LoginRespuestaDssDto();
        respuesta.setExpediente(123);
        respuesta.setDatos(datos);
        LoginResponseDssDto serviceResponse = new LoginResponseDssDto("", respuesta);
        given(loginService.consumirPerfilesMenu(anyInt(), anyString(), anyString())).willReturn(serviceResponse);
        String credentialRef = credentialVault.store("usuario.demo", "pass1234");

        mockMvc.perform(post("/usuario")
                        .with(csrf())
                        .with(user("usuario.demo"))
                        .param("perfil", "1")
                        .sessionAttr("usuario", "usuario.demo")
                        .sessionAttr("authCredentialRef", credentialRef))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/onboarding/1"));
    }
}
