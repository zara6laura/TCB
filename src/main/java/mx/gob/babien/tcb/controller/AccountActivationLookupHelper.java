package mx.gob.babien.tcb.controller;

import java.util.List;
import java.util.Set;
import mx.gob.babien.tcb.dto.request.ClienteBusquedaRequestDto;
import mx.gob.babien.tcb.dto.response.ClienteEncontradoDto;
import org.springframework.stereotype.Component;

@Component
public class AccountActivationLookupHelper {
    public static final String DEFAULT_ACCOUNT_TYPE = "CUENTA AHORRO TRADICIONAL";
    private static final Set<String> ALLOWED_ACCOUNT_TYPES = Set.of(
            "CUENTA FÁCIL BIENESTAR",
            "CUENTA AHORRO TRADICIONAL",
            "CUENTA AHORRO INFONAVIT",
            "DEBICUENTA CON INTERESES",
            "CUENTA OPERATIVA AHORRO INFANTIL",
            "NOMINA BASICA BIENESTAR",
            "DEBICUENTA BASICA"
    );

    public String resolveAllowedAccountType(String rawType) {
        if (rawType == null || rawType.isBlank()) {
            return DEFAULT_ACCOUNT_TYPE;
        }
        String normalizedType = rawType.trim();
        return ALLOWED_ACCOUNT_TYPES.contains(normalizedType) ? normalizedType : DEFAULT_ACCOUNT_TYPE;
    }

    public ClienteBusquedaRequestDto buildBuscarClienteRequest(String idCte) {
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

    public String buildTitular(ClienteEncontradoDto cliente) {
        if (cliente == null) {
            return "";
        }
        return List.of(
                normalizeLookupValue(cliente.getNombre()),
                normalizeLookupValue(cliente.getApePat()),
                normalizeLookupValue(cliente.getApeMat())
        ).stream().filter(value -> !value.isBlank()).reduce((left, right) -> left + " " + right).orElse("");
    }

    public String resolveFecha(ClienteEncontradoDto cliente, String fallbackDate) {
        if (cliente == null) {
            return fallbackDate;
        }
        String fechaAlta = normalizeLookupValue(cliente.getFechaAlta());
        return fechaAlta.isBlank() ? fallbackDate : fechaAlta;
    }

    public String normalizeLookupValue(String value) {
        return value == null ? "" : value.trim();
    }
}
