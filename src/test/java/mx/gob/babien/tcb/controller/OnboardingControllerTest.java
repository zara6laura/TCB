package mx.gob.babien.tcb.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.hamcrest.Matchers.matchesPattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.mockito.ArgumentCaptor;
import mx.gob.babien.tcb.config.SecurityConfig;
import mx.gob.babien.tcb.controller.AccountActivationLookupHelper;
import mx.gob.babien.tcb.dto.response.AltaClienteResponseDto;
import mx.gob.babien.tcb.dto.response.AccountActivationResponseDto;
import mx.gob.babien.tcb.dto.response.CatalogoGeneralResponseDto;
import mx.gob.babien.tcb.dto.response.CatalogoRegistroDto;
import mx.gob.babien.tcb.dto.response.ClienteBusquedaResponseDto;
import mx.gob.babien.tcb.dto.response.ClienteEncontradoDto;
import mx.gob.babien.tcb.dto.response.CodigoEstadoRegistroDto;
import mx.gob.babien.tcb.dto.response.CodigoPostalRegistroDto;
import mx.gob.babien.tcb.dto.response.CodigoPostalResponseDto;
import mx.gob.babien.tcb.dto.request.ClienteBusquedaRequestDto;
import mx.gob.babien.tcb.service.AltaClienteService;
import mx.gob.babien.tcb.service.AccountActivationService;
import mx.gob.babien.tcb.service.CatalogoGeneralService;
import mx.gob.babien.tcb.service.ClienteBusquedaService;
import mx.gob.babien.tcb.service.CodigoEstadoService;
import mx.gob.babien.tcb.service.CodigoPostalService;
import mx.gob.babien.tcb.util.CurpUtils;
import java.util.List;

@WebMvcTest({
        OnboardingController.class,
        OnboardingAltaClienteFormController.class,
        OnboardingApiController.class,
        AperturaCuentaController.class
})
@Import({
        CurpUtils.class,
        SecurityConfig.class,
        AccountActivationLookupHelper.class,
        AccountActivationLookupFacade.class,
        OnboardingAltaClienteRequestNormalizer.class,
        OnboardingSubmissionTokenManager.class
})
@WithMockUser(username = "tester")
class OnboardingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AltaClienteService altaClienteService;

    @MockBean
    private AccountActivationService accountActivationService;

    @MockBean
    private ClienteBusquedaService clienteBusquedaService;

    @MockBean
    private CatalogoGeneralService catalogoGeneralService;

    @MockBean
    private CodigoEstadoService codigoEstadoService;

    @MockBean
    private CodigoPostalService codigoPostalService;

    @Test
    void shouldRedirectRootToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void shouldRenderOnboardingForValidStep() throws Exception {
        mockMvc.perform(get("/onboarding/2"))
                .andExpect(status().isOk())
                .andExpect(view().name("onboarding"))
                .andExpect(model().attribute("step", 2))
                .andExpect(model().attribute("totalSteps", 5))
                .andExpect(model().attribute("progress", 40))
                .andExpect(model().attribute("hasPrevious", true))
                .andExpect(model().attribute("hasNext", true))
                .andExpect(model().attribute("previousStep", 1))
                .andExpect(model().attribute("nextStep", 3))
                .andExpect(model().attribute("curp", ""))
                .andExpect(model().attribute("generoCurp", ""))
                .andExpect(model().attribute("fechaNacimientoCurp", ""))
                .andExpect(model().attribute("entidadFederativaCurp", ""))
                .andExpect(model().attribute("paisCurp", ""));
    }

    @Test
    void shouldDisableAutocompleteOnAccountNumberFields() throws Exception {
        String branchInput = "(?s).*<input\\b(?=[^>]*\\bid=\"accountBranchNumberInput\")"
                + "(?=[^>]*\\bautocomplete=\"off\")[^>]*>.*";
        String agreementInput = "(?s).*<input\\b(?=[^>]*\\bid=\"accountNumAcInput\")"
                + "(?=[^>]*\\bautocomplete=\"off\")[^>]*>.*";

        for (String url : List.of("/onboarding/5", "/onboarding/apertura-cuenta/detalle")) {
            mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    .andExpect(content().string(matchesPattern(branchInput)))
                    .andExpect(content().string(matchesPattern(agreementInput)));
        }
    }

    @Test
    void shouldRenderHamburgerMenuOnBothAccountPages() throws Exception {
        for (String url : List.of("/onboarding/1", "/onboarding/apertura-cuenta/detalle")) {
            mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    .andExpect(content().string(matchesPattern(
                            "(?s).*<button\\b(?=[^>]*\\bid=\"sidebarMenuButton\")"
                                    + "(?=[^>]*\\baria-controls=\"onboardingSidebar\")"
                                    + "(?=[^>]*\\baria-expanded=\"true\")[^>]*>.*")))
                    .andExpect(content().string(matchesPattern(
                            "(?s).*<dialog\\b(?=[^>]*\\bid=\"onboardingSidebar\")"
                                    + "(?=[^>]*\\bopen(?:\\s|=|>))[^>]*>.*")))
                    .andExpect(content().string(matchesPattern(
                            "(?s).*<button\\b(?=[^>]*\\bid=\"sidebarCloseButton\")[^>]*>.*")))
                    .andExpect(content().string(matchesPattern(
                            "(?s).*<button\\b(?=[^>]*\\bid=\"sidebarLogoutButton\")[^>]*>.*")));
        }
    }

    @Test
    void shouldRedirectToFirstStepForOutOfRangeStep() throws Exception {
        mockMvc.perform(get("/onboarding/0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/onboarding/1"));
    }

    @Test
    void shouldRedirectDocumentosToStepThree() throws Exception {
        mockMvc.perform(get("/onboarding/documentos"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/onboarding/3"));
    }

    @Test
    void shouldUseDefaultAccountTypeWhenMissing() throws Exception {
        mockMvc.perform(get("/onboarding/apertura-cuenta/detalle"))
                .andExpect(status().isOk())
                .andExpect(view().name("apertura-cuenta-detalle"))
                .andExpect(model().attribute("tipoCuenta", "03 | 11 | B001 | 001 | CUENTA FÁCIL BIENESTAR"));
    }

    @Test
    void shouldLookupClientInAperturaCuentaDetalleUsingPostBack() throws Exception {
        ClienteEncontradoDto cliente = new ClienteEncontradoDto();
        cliente.setNombre("JOSEFINA");
        cliente.setApePat("HERNANDEZ");
        cliente.setApeMat("");
        cliente.setCurp("HEXJ420317MVZRXS00");
        cliente.setFechaAlta("2011-04-22");
        ClienteBusquedaResponseDto response = new ClienteBusquedaResponseDto();
        response.setEstatus(0);
        response.setClientes(List.of(cliente));
        given(clienteBusquedaService.buscarCliente(any())).willReturn(response);

        mockMvc.perform(post("/onboarding/apertura-cuenta/detalle/buscar")
                        .with(csrf())
                        .param("idCte", "0010201925")
                        .param("tipo", "CUENTA FÁCIL BIENESTAR"))
                .andExpect(status().isOk())
                .andExpect(view().name("apertura-cuenta-detalle"))
                .andExpect(model().attribute("tipoCuenta", "CUENTA FÁCIL BIENESTAR"))
                .andExpect(model().attribute("accountIdInterna", "0010201925"))
                .andExpect(model().attribute("accountTitular", "JOSEFINA HERNANDEZ"))
                .andExpect(model().attribute("accountCurp", "HEXJ420317MVZRXS00"))
                .andExpect(model().attribute("accountFecha", "2011-04-22"))
                .andExpect(model().attribute("accountLookupError", false));
    }

    @Test
    void shouldLookupClientThroughAsyncEndpoint() throws Exception {
        ClienteEncontradoDto cliente = new ClienteEncontradoDto();
        cliente.setNombre("JOSEFINA");
        cliente.setApePat("HERNANDEZ");
        cliente.setApeMat("");
        cliente.setCurp("HEXJ420317MVZRXS00");
        cliente.setFechaAlta("2011-04-22");
        ClienteBusquedaResponseDto response = new ClienteBusquedaResponseDto();
        response.setEstatus(0);
        response.setClientes(List.of(cliente));
        given(clienteBusquedaService.buscarCliente(any())).willReturn(response);

        mockMvc.perform(post("/onboarding/apertura-cuenta/detalle/buscar-async")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idCte":"0010201925","tipo":"CUENTA FÁCIL BIENESTAR"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.idInterna").value("0010201925"))
                .andExpect(jsonPath("$.titular").value("JOSEFINA HERNANDEZ"))
                .andExpect(jsonPath("$.curp").value("HEXJ420317MVZRXS00"))
                .andExpect(jsonPath("$.hasError").value(false));
    }

    @Test
    void shouldRejectInvalidInternalIdInAsyncLookup() throws Exception {
        mockMvc.perform(post("/onboarding/apertura-cuenta/detalle/buscar-async")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idCte":"12345","tipo":"CUENTA AHORRO TRADICIONAL"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La Id. Interna debe tener exactamente 10 dígitos."));
    }

    @Test
    void shouldActivateAccountThroughConfiguredApplicationRoute() throws Exception {
        AccountActivationResponseDto response = new AccountActivationResponseDto(
                new AccountActivationResponseDto.Respuesta(
                        0,
                        new AccountActivationResponseDto.ErrorServicio("        ", ""),
                        new AccountActivationResponseDto.Datos(
                                "ALTADCTA",
                                "0411410002159 ",
                                new AccountActivationResponseDto.Registro(
                                        "1348262104",
                                        "166180013482621049",
                                        "000",
                                        "PROCESO CORRECTO              "
                                )
                        )
                )
        );
        given(accountActivationService.activateAccount(any())).willReturn(response);

        mockMvc.perform(post("/onboarding/apertura-cuenta/activar")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numSucursal\":\"0908\",\"idInterno\":\"0023782302\",\"idTrfa\":\"0311B001001\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.respuesta.estatus").value(0))
                .andExpect(jsonPath("$.respuesta.datos.numTask").value("0411410002159 "))
                .andExpect(jsonPath("$.respuesta.datos.registros.clabe").value("166180013482621049"));
    }

    @Test
    void shouldRejectActivationWithMissingRequiredFields() throws Exception {
        mockMvc.perform(post("/onboarding/apertura-cuenta/activar")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"numSucursal\":\"\",\"idInterno\":\"0023782302\",\"idTrfa\":\"0311B001001\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldShowValidationMessageWhenIdInternaIsMissingInAperturaCuentaDetallePostBack() throws Exception {
        mockMvc.perform(post("/onboarding/apertura-cuenta/detalle/buscar")
                        .with(csrf())
                        .param("idCte", " "))
                .andExpect(status().isOk())
                .andExpect(view().name("apertura-cuenta-detalle"))
                .andExpect(model().attribute("accountIdInterna", ""))
                .andExpect(model().attribute("accountTitular", ""))
                .andExpect(model().attribute("accountCurp", ""))
                .andExpect(model().attribute("accountLookupError", true));
    }

    @Test
    void shouldShowValidationMessageWhenIdInternaHasInvalidCharactersInAperturaCuentaDetallePostBack() throws Exception {
        mockMvc.perform(post("/onboarding/apertura-cuenta/detalle/buscar")
                        .with(csrf())
                        .param("idCte", "00102019<>25"))
                .andExpect(status().isOk())
                .andExpect(view().name("apertura-cuenta-detalle"))
                .andExpect(model().attribute("accountLookupError", true))
                .andExpect(model().attribute("accountClientLookupMessage", "La Id. Interna contiene datos inválidos."));
    }

    @Test
    void shouldLookupClientInOnboardingStepFiveUsingPostBack() throws Exception {
        ClienteEncontradoDto cliente = new ClienteEncontradoDto();
        cliente.setNombre("JOSEFINA");
        cliente.setApePat("HERNANDEZ");
        cliente.setApeMat("");
        cliente.setCurp("HEXJ420317MVZRXS00");
        cliente.setFechaAlta("2011-04-22");
        ClienteBusquedaResponseDto response = new ClienteBusquedaResponseDto();
        response.setEstatus(0);
        response.setClientes(List.of(cliente));
        given(clienteBusquedaService.buscarCliente(any())).willReturn(response);

        mockMvc.perform(post("/onboarding/5/buscar")
                        .with(csrf())
                        .param("idCte", "0010201925")
                        .param("tipo", "CUENTA FÁCIL BIENESTAR"))
                .andExpect(status().isOk())
                .andExpect(view().name("onboarding"))
                .andExpect(model().attribute("step", 5))
                .andExpect(model().attribute("tipoCuenta", "CUENTA FÁCIL BIENESTAR"))
                .andExpect(model().attribute("accountIdInterna", "0010201925"))
                .andExpect(model().attribute("accountTitular", "JOSEFINA HERNANDEZ"))
                .andExpect(model().attribute("accountCurp", "HEXJ420317MVZRXS00"))
                .andExpect(model().attribute("accountFecha", "2011-04-22"))
                .andExpect(model().attribute("accountLookupError", false));
    }

    @Test
    void shouldLookupStoredClientIdAutomaticallyWhenOpeningStepFive() throws Exception {
        mockMvc.perform(get("/onboarding/5")
                        .sessionAttr(OnboardingAltaClienteFormController.ID_CLIENTE_ALTA_SESSION_KEY, "4232566"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("accountIdInterna", "4232566"))
                .andExpect(model().attribute("autoLookupClient", true))
                .andExpect(model().attribute("accountTitular", ""))
                .andExpect(model().attribute("accountCurp", ""));
    }

    @Test
    void shouldUseAltaClienteIdForAutomaticLookupAfterStepFourSubmission() throws Exception {
        var stepFour = mockMvc.perform(get("/onboarding/4"))
                .andExpect(status().isOk())
                .andReturn();
        String submissionToken = (String) stepFour.getModelAndView().getModel()
                .get("altaClienteSubmissionToken");
        org.springframework.mock.web.MockHttpSession session =
                (org.springframework.mock.web.MockHttpSession) stepFour.getRequest().getSession(false);

        given(altaClienteService.altaCliente(any()))
                .willReturn(new AltaClienteResponseDto("AR01", "4232566"));

        mockMvc.perform(post("/onboarding/altacliente")
                        .with(csrf())
                        .session(session)
                        .param("submissionToken", submissionToken)
                        .param("idUsuario", "USR01")
                        .param("tpoId", "INE")
                        .param("numId", "1710050789154")
                        .param("numSuc", "162")
                        .param("nombre", "GABRIEL")
                        .param("primApe", "PAZ")
                        .param("curp", "PASG800809HDFZNB05")
                        .param("fecNacto", "1980/08/09"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/onboarding/4"));

        mockMvc.perform(get("/onboarding/5").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("accountIdInterna", "4232566"))
                .andExpect(model().attribute("autoLookupClient", true));
    }

    @Test
    void shouldStoreSelectedClientIdAndRedirectToAccountActivation() throws Exception {
        var selectionResult = mockMvc.perform(post("/onboarding/5/seleccionar")
                        .with(csrf())
                        .param("idCte", "0010201925"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.redirectUrl").value("/onboarding/5"))
                .andReturn();
        org.springframework.mock.web.MockHttpSession session =
                (org.springframework.mock.web.MockHttpSession) selectionResult.getRequest().getSession(false);

        mockMvc.perform(get("/onboarding/5").session(session))
                .andExpect(status().isOk())
                .andExpect(model().attribute("accountIdInterna", "0010201925"))
                .andExpect(model().attribute("autoLookupClient", true));
    }

    @Test
    void shouldRejectInvalidSelectedClientId() throws Exception {
        mockMvc.perform(post("/onboarding/5/seleccionar")
                        .with(csrf())
                        .param("idCte", "00102019<>25"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("La Id. Interna contiene caracteres no permitidos."));
    }

    @Test
    void shouldSearchByIdClienteThroughAutomaticLookupApi() throws Exception {
        ClienteBusquedaResponseDto response = new ClienteBusquedaResponseDto();
        response.setEstatus(0);
        response.setClientes(List.of());
        given(clienteBusquedaService.buscarCliente(any())).willReturn(response);

        mockMvc.perform(post("/onboarding/buscar-cliente")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ACCION":"C",
                                  "IDCTE":"0010201925"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estatus").value(0));

        ArgumentCaptor<ClienteBusquedaRequestDto> requestCaptor =
                ArgumentCaptor.forClass(ClienteBusquedaRequestDto.class);
        verify(clienteBusquedaService).buscarCliente(requestCaptor.capture());
        org.junit.jupiter.api.Assertions.assertEquals("0010201925", requestCaptor.getValue().getIdCte());
    }

    @Test
    void shouldShowValidationMessageWhenIdInternaIsMissingInOnboardingStepFivePostBack() throws Exception {
        mockMvc.perform(post("/onboarding/5/buscar")
                        .with(csrf())
                        .param("idCte", " "))
                .andExpect(status().isOk())
                .andExpect(view().name("onboarding"))
                .andExpect(model().attribute("step", 5))
                .andExpect(model().attribute("accountIdInterna", ""))
                .andExpect(model().attribute("accountTitular", ""))
                .andExpect(model().attribute("accountCurp", ""))
                .andExpect(model().attribute("accountLookupError", true));
    }

    @Test
    void shouldShowValidationMessageWhenIdInternaHasInvalidCharactersInOnboardingStepFivePostBack() throws Exception {
        mockMvc.perform(post("/onboarding/5/buscar")
                        .with(csrf())
                        .param("idCte", "00102019<>25"))
                .andExpect(status().isOk())
                .andExpect(view().name("onboarding"))
                .andExpect(model().attribute("step", 5))
                .andExpect(model().attribute("accountLookupError", true))
                .andExpect(model().attribute("accountClientLookupMessage", "La Id. Interna contiene datos inválidos."));
    }

    @Test
    void shouldRejectAltaClienteFormWhenSubmissionTokenIsMissing() throws Exception {
        mockMvc.perform(post("/onboarding/altacliente")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/onboarding/4"))
                .andExpect(flash().attributeExists("altaClienteError"));
    }

    @Test
    void shouldReturnCurpDataWhenCurpIsValid() throws Exception {
        mockMvc.perform(get("/onboarding/curp-datos").param("curp", "PASG800809MDFZNA05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.genero").value("M"))
                .andExpect(jsonPath("$.fechaNacimiento").value("1980/08/09"))
                .andExpect(jsonPath("$.entidadFederativa").value("DISTRITO FEDERAL"))
                .andExpect(jsonPath("$.pais").value("MEXICO"));
    }

    @Test
    void shouldReturnBadRequestWhenCurpIsInvalid() throws Exception {
        mockMvc.perform(get("/onboarding/curp-datos").param("curp", "CURP_INVALIDA"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldReturnAltaClienteResponse() throws Exception {
        given(altaClienteService.altaCliente(any())).willReturn(new AltaClienteResponseDto("BAJO", "4232566"));

        mockMvc.perform(post("/onboarding/altacliente")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ID USUARIO":"USR01",
                                  "TPO-ID":"INE",
                                  "NUM-ID":"1710050789154",
                                  "NUM-SUC":"162",
                                  "NOMBRE":"GABRIEL",
                                  "PRIM-APE":"PAZ",
                                  "CURP":"PASG800809HDFZNB05",
                                  "FEC-NACTO":"1980/08/09"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("BAJO"))
                .andExpect(jsonPath("$.idInterna").value("4232566"));
    }

    @Test
    void shouldReturnClienteCoincidencesWhenSearching() throws Exception {
        ClienteEncontradoDto cliente = new ClienteEncontradoDto();
        cliente.setIdCte("4232566");
        cliente.setNombre("GABRIEL");
        cliente.setApePat("PAZ");
        cliente.setApeMat("SANTA ANA");
        cliente.setCurp("PASG800809HDFZNB05");
        cliente.setGenero("H");
        ClienteBusquedaResponseDto response = new ClienteBusquedaResponseDto();
        response.setEstatus(0);
        response.setCodigo("OK");
        response.setMensaje("Coincidencias encontradas");
        response.setClientes(List.of(cliente));
        given(clienteBusquedaService.buscarCliente(any())).willReturn(response);

        mockMvc.perform(post("/onboarding/buscar-cliente")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "CURP":"PASG800809HDFZNB05",
                                  "NOMBRE":"GABRIEL",
                                  "APAT":"PAZ",
                                  "AMAT":"SANTA ANA",
                                  "GENERO":"H"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("OK"))
                .andExpect(jsonPath("$.clientes[0].idCte").value("4232566"))
                .andExpect(jsonPath("$.clientes[0].curp").value("PASG800809HDFZNB05"));
    }

    @Test
    void shouldReturnGeneralCatalogResponse() throws Exception {
        CatalogoRegistroDto registro = new CatalogoRegistroDto();
        registro.setCodTblRef("00022");
        registro.setClaveFila("01");
        registro.setDescrCorta("COMERCIO");
        CatalogoGeneralResponseDto response = new CatalogoGeneralResponseDto();
        response.setEstatus(0);
        response.setRegistros(List.of(registro));
        given(catalogoGeneralService.consumirCatalogo(any())).willReturn(response);

        mockMvc.perform(post("/onboarding/catalogos/general")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "COD_TBL_REF":"00022",
                                  "COD_APLCCN_SUBAPL":"POT",
                                  "numeropagina":"1"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estatus").value(0))
                .andExpect(jsonPath("$.registros[0].COD_TBL_REF").value("00022"))
                .andExpect(jsonPath("$.registros[0].CLAVE_FILA").value("01"))
                .andExpect(jsonPath("$.registros[0].DESCR_CORTA").value("COMERCIO"));
    }

    @Test
    void shouldReturnCodigoPostalResponse() throws Exception {
        CodigoPostalRegistroDto registro = new CodigoPostalRegistroDto();
        registro.setCodPostal("56577");
        registro.setCodLocalidad("DVAPU11DV");
        registro.setNomLocalidad("IXTAPALUCA");
        CodigoPostalResponseDto response = new CodigoPostalResponseDto();
        response.setEstatus(0);
        response.setRegistros(List.of(registro));
        given(codigoPostalService.consumirCodigoPostal(any())).willReturn(response);

        mockMvc.perform(post("/onboarding/codigos-postal")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "CODPOSTAL":"56577"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estatus").value(0))
                .andExpect(jsonPath("$.registros[0].CODPOSTAL").value("56577"))
                .andExpect(jsonPath("$.registros[0].CODLOCALIDAD").value("DVAPU11DV"))
                .andExpect(jsonPath("$.registros[0].NOMLOCALIDAD").value("IXTAPALUCA"));
    }

    @Test
    void shouldReturnBadRequestForInvalidCodigoPostalRequest() throws Exception {
        mockMvc.perform(post("/onboarding/codigos-postal")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "CODPOSTAL":"56A7"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void shouldReturnCodigoEstadoResponse() throws Exception {
        CodigoEstadoRegistroDto registro = new CodigoEstadoRegistroDto();
        registro.setCodEstado("01");
        registro.setNomEstado("AGUASCALIENTES");
        registro.setCodPais("412");
        registro.setNomPais("MEXICO");
        given(codigoEstadoService.consumirCodigoEstado(any())).willReturn(registro);

        mockMvc.perform(post("/onboarding/codigo-estado")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "CODESTADO": 1
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.CODESTADO").value("01"))
                .andExpect(jsonPath("$.NOMESTADO").value("AGUASCALIENTES"))
                .andExpect(jsonPath("$.CODPAIS").value("412"))
                .andExpect(jsonPath("$.NOMPAIS").value("MEXICO"));
    }
}
