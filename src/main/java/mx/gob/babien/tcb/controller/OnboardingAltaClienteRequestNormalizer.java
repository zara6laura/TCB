package mx.gob.babien.tcb.controller;

import jakarta.servlet.http.HttpServletRequest;
import java.util.HashSet;
import java.util.Set;
import mx.gob.babien.tcb.dto.request.AltaClienteRequestDto;
import mx.gob.babien.tcb.util.FormTextNormalizer;
import org.springframework.stereotype.Component;

@Component
public class OnboardingAltaClienteRequestNormalizer {
    private static final String BLANK_VALUE = " ";
    private static final String DEFAULT_DOM_REG_OCUPACION = "1";
    private static final String YES_VALUE = "S";

    public void normalize(AltaClienteRequestDto request, HttpServletRequest httpRequest) {
        FormTextNormalizer.sanitizeStringFields(request);
        Set<String> fuentesIngreso = resolveMultiValues(httpRequest, "fuenteIngresos");
        Set<String> usosCuenta = resolveMultiValues(httpRequest, "usoCuenta");
        request.setFteingrSueldos(fuentesIngreso.contains("sueldos") ? YES_VALUE : BLANK_VALUE);
        request.setFteingrHonorarios(fuentesIngreso.contains("honorarios") ? YES_VALUE : BLANK_VALUE);
        request.setFteingrActvComercial(fuentesIngreso.contains("actividad_comercial") ? YES_VALUE : BLANK_VALUE);
        request.setFteingrArrendamto(fuentesIngreso.contains("arrendamiento") ? YES_VALUE : BLANK_VALUE);
        request.setFteingrOtros(fuentesIngreso.contains("otros") ? YES_VALUE : BLANK_VALUE);
        request.setUsoctaAdmIngreYGasts(usosCuenta.contains("adm_ingresos") ? YES_VALUE : BLANK_VALUE);
        request.setUsoctaPagoServs(usosCuenta.contains("pago_servicios") ? YES_VALUE : BLANK_VALUE);
        request.setUsoctaDeptoNomin(usosCuenta.contains("deposito_nomina") ? YES_VALUE : BLANK_VALUE);
        request.setUsoctaOtros(usosCuenta.contains("otros") ? YES_VALUE : BLANK_VALUE);
        request.setOperaDepositos(resolveFlagValue(httpRequest, "operaDepositos"));
        request.setOperaRetiros(resolveFlagValue(httpRequest, "operaRetiros"));
        request.setOperaCobroGiros(resolveFlagValue(httpRequest, "operaCobroGiros"));
        request.setOperaTransferencias(resolveFlagValue(httpRequest, "operaTransferencias"));
        if (request.getDomRegOcupacion() == null || request.getDomRegOcupacion().isBlank()) {
            request.setDomRegOcupacion(DEFAULT_DOM_REG_OCUPACION);
        }
        normalizeSelectFieldsToBlank(request);
        populateDocumentCodes(request, httpRequest);
    }

    private Set<String> resolveMultiValues(HttpServletRequest request, String fieldName) {
        Set<String> resolvedValues = new HashSet<>();
        String[] requestValues = request.getParameterValues(fieldName);
        if (requestValues == null || requestValues.length == 0) {
            return resolvedValues;
        }
        for (String rawValue : requestValues) {
            if (rawValue == null || rawValue.isBlank()) {
                continue;
            }
            for (String splitValue : rawValue.split(",")) {
                if (!splitValue.isBlank()) {
                    resolvedValues.add(splitValue.trim());
                }
            }
        }
        return resolvedValues;
    }

    private String resolveFlagValue(HttpServletRequest request, String fieldName) {
        String[] values = request.getParameterValues(fieldName);
        if (values == null || values.length == 0) {
            return BLANK_VALUE;
        }
        for (String value : values) {
            if (YES_VALUE.equalsIgnoreCase(value)) {
                return YES_VALUE;
            }
        }
        return BLANK_VALUE;
    }

    private void populateDocumentCodes(AltaClienteRequestDto request, HttpServletRequest httpRequest) {
        if (!hasDocumentCheckboxSelection(httpRequest)) {
            request.setCodDoc1(valueOrBlank(request.getCodDoc1()));
            request.setDescCod1(valueOrBlank(request.getDescCod1()));
            request.setCodDoc2(valueOrBlank(request.getCodDoc2()));
            request.setDescCod2(valueOrBlank(request.getDescCod2()));
            request.setCodDoc3(valueOrBlank(request.getCodDoc3()));
            request.setDescCod3(valueOrBlank(request.getDescCod3()));
            request.setCodDoc4(valueOrBlank(request.getCodDoc4()));
            request.setDescCod4(valueOrBlank(request.getDescCod4()));
            return;
        }
        setDocumentCodePair(request, 1, isChecked(httpRequest, "docComprobanteIngresos"), "23", "COMPROBANTE DE INGRESOS");
        setDocumentCodePair(request, 2, isChecked(httpRequest, "docActaConstitutiva"), "2A", "ACTA CONSTITUTIVA");
        setDocumentCodePair(request, 3, isChecked(httpRequest, "docActaDefuncion"), "VL", "ACTA DE DEFUNCION");
        setDocumentCodePair(request, 4, isChecked(httpRequest, "docActaNacimiento"), "VK", "ACTA DE NACIMIENTO");
    }

    private boolean hasDocumentCheckboxSelection(HttpServletRequest request) {
        String[] documentFields = {
                "docComprobanteIngresos",
                "docActaConstitutiva",
                "docActaDefuncion",
                "docActaNacimiento"
        };
        for (String documentField : documentFields) {
            if (request.getParameter(documentField) != null) {
                return true;
            }
        }
        return false;
    }

    private void normalizeSelectFieldsToBlank(AltaClienteRequestDto request) {
        request.setCodPaisNal(valueOrBlank(request.getCodPaisNal()));
        request.setCodPaisRes(valueOrBlank(request.getCodPaisRes()));
        request.setRegFisc(valueOrBlank(request.getRegFisc()));
        request.setCodEdoCivil(valueOrBlank(request.getCodEdoCivil()));
        request.setCodRegMatrimonio(valueOrBlank(request.getCodRegMatrimonio()));
        request.setCodCno(valueOrBlank(request.getCodCno()));
        request.setCodCnae(valueOrBlank(request.getCodCnae()));
        request.setDomTipoCalle(valueOrBlank(request.getDomTipoCalle()));
    }

    private String valueOrBlank(String value) {
        return value == null || value.isBlank() ? BLANK_VALUE : value;
    }

    private boolean isChecked(HttpServletRequest request, String fieldName) {
        return request.getParameter(fieldName) != null;
    }

    private void setDocumentCodePair(AltaClienteRequestDto request, int index, boolean selected, String code, String description) {
        String resolvedCode = selected ? code : BLANK_VALUE;
        String resolvedDescription = selected ? description : BLANK_VALUE;
        switch (index) {
            case 1 -> {
                request.setCodDoc1(resolvedCode);
                request.setDescCod1(resolvedDescription);
            }
            case 2 -> {
                request.setCodDoc2(resolvedCode);
                request.setDescCod2(resolvedDescription);
            }
            case 3 -> {
                request.setCodDoc3(resolvedCode);
                request.setDescCod3(resolvedDescription);
            }
            case 4 -> {
                request.setCodDoc4(resolvedCode);
                request.setDescCod4(resolvedDescription);
            }
            default -> throw new IllegalArgumentException("Índice de documento no soportado: " + index);
        }
    }
}
