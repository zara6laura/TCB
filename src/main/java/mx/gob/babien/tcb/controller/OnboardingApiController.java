package mx.gob.babien.tcb.controller;

import jakarta.validation.Valid;
import mx.gob.babien.tcb.dto.request.AltaClienteRequestDto;
import mx.gob.babien.tcb.dto.request.CatalogoGeneralRequestDto;
import mx.gob.babien.tcb.dto.request.ClienteBusquedaRequestDto;
import mx.gob.babien.tcb.dto.request.CodigoEstadoRequestDto;
import mx.gob.babien.tcb.dto.request.CodigoPostalRequestDto;
import mx.gob.babien.tcb.dto.response.AltaClienteResponseDto;
import mx.gob.babien.tcb.dto.response.CatalogoGeneralResponseDto;
import mx.gob.babien.tcb.dto.response.ClienteBusquedaResponseDto;
import mx.gob.babien.tcb.dto.response.CodigoEstadoRegistroDto;
import mx.gob.babien.tcb.dto.response.CodigoPostalResponseDto;
import mx.gob.babien.tcb.dto.response.CurpDatosResponseDto;
import mx.gob.babien.tcb.model.CurpData;
import mx.gob.babien.tcb.service.AltaClienteService;
import mx.gob.babien.tcb.service.CatalogoGeneralService;
import mx.gob.babien.tcb.service.ClienteBusquedaService;
import mx.gob.babien.tcb.service.CodigoEstadoService;
import mx.gob.babien.tcb.service.CodigoPostalService;
import mx.gob.babien.tcb.util.CurpUtils;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OnboardingApiController {
    private static final String ONBOARDING_BASE_PATH = "/onboarding";

    private final CurpUtils curpUtils;
    private final AltaClienteService altaClienteService;
    private final ClienteBusquedaService clienteBusquedaService;
    private final CatalogoGeneralService catalogoGeneralService;
    private final CodigoEstadoService codigoEstadoService;
    private final CodigoPostalService codigoPostalService;

    public OnboardingApiController(
            CurpUtils curpUtils,
            AltaClienteService altaClienteService,
            ClienteBusquedaService clienteBusquedaService,
            CatalogoGeneralService catalogoGeneralService,
            CodigoEstadoService codigoEstadoService,
            CodigoPostalService codigoPostalService
    ) {
        this.curpUtils = curpUtils;
        this.altaClienteService = altaClienteService;
        this.clienteBusquedaService = clienteBusquedaService;
        this.catalogoGeneralService = catalogoGeneralService;
        this.codigoEstadoService = codigoEstadoService;
        this.codigoPostalService = codigoPostalService;
    }

    @GetMapping(ONBOARDING_BASE_PATH + "/curp-datos")
    public ResponseEntity<CurpDatosResponseDto> curpDatos(@RequestParam(name = "curp") String curp) {
        CurpData curpData = curpUtils.extractCurpData(curp);
        CurpDatosResponseDto response = new CurpDatosResponseDto();
        response.setCurp(curpData.curp());
        response.setGenero(curpData.genero());
        response.setFechaNacimiento(curpData.fechaNacimiento());
        response.setEntidadFederativa(curpData.entidadFederativa());
        response.setPais(curpData.pais());
        return ResponseEntity.ok(response);
    }

    @PostMapping(
            value = ONBOARDING_BASE_PATH + "/altacliente",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<AltaClienteResponseDto> altaClienteApiSubmit(@Valid @RequestBody AltaClienteRequestDto request) {
        return ResponseEntity.ok(altaClienteService.altaCliente(request));
    }

    @PostMapping(
            value = ONBOARDING_BASE_PATH + "/buscar-cliente",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<ClienteBusquedaResponseDto> buscarCliente(@Valid @RequestBody ClienteBusquedaRequestDto request) {
        return ResponseEntity.ok(clienteBusquedaService.buscarCliente(request));
    }

    @PostMapping(
            value = ONBOARDING_BASE_PATH + "/catalogos/general",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<CatalogoGeneralResponseDto> consumirCatalogoGeneral(@Valid @RequestBody CatalogoGeneralRequestDto request) {
        return ResponseEntity.ok(catalogoGeneralService.consumirCatalogo(request));
    }

    @PostMapping(
            value = ONBOARDING_BASE_PATH + "/codigo-estado",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<CodigoEstadoRegistroDto> consumirCodigoEstado(@Valid @RequestBody CodigoEstadoRequestDto request) {
        return ResponseEntity.ok(codigoEstadoService.consumirCodigoEstado(request));
    }

    @PostMapping(
            value = ONBOARDING_BASE_PATH + "/codigos-postal",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<CodigoPostalResponseDto> consumirCodigoPostal(@Valid @RequestBody CodigoPostalRequestDto request) {
        return ResponseEntity.ok(codigoPostalService.consumirCodigoPostal(request));
    }
}
