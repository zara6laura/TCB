package mx.gob.babien.tcb.controller;

import static org.assertj.core.api.Assertions.assertThat;

import mx.gob.babien.tcb.dto.request.AltaClienteRequestDto;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class OnboardingAltaClienteRequestNormalizerTest {

    private final OnboardingAltaClienteRequestNormalizer normalizer = new OnboardingAltaClienteRequestNormalizer();

    @Test
    void shouldNormalizeFlagsDefaultsAndSelectedDocuments() {
        AltaClienteRequestDto request = new AltaClienteRequestDto();
        request.setDomRegOcupacion("");

        MockHttpServletRequest httpRequest = new MockHttpServletRequest();
        httpRequest.addParameter("fuenteIngresos", "sueldos,otros");
        httpRequest.addParameter("usoCuenta", "adm_ingresos", "deposito_nomina");
        httpRequest.addParameter("operaDepositos", "S");
        httpRequest.addParameter("operaRetiros", "n");
        httpRequest.addParameter("docComprobanteIngresos", "on");
        httpRequest.addParameter("docActaNacimiento", "on");

        normalizer.normalize(request, httpRequest);

        assertThat(request.getFteingrSueldos()).isEqualTo("S");
        assertThat(request.getFteingrOtros()).isEqualTo("S");
        assertThat(request.getFteingrHonorarios()).isEqualTo(" ");
        assertThat(request.getUsoctaAdmIngreYGasts()).isEqualTo("S");
        assertThat(request.getUsoctaDeptoNomin()).isEqualTo("S");
        assertThat(request.getUsoctaPagoServs()).isEqualTo(" ");
        assertThat(request.getOperaDepositos()).isEqualTo("S");
        assertThat(request.getOperaRetiros()).isEqualTo(" ");
        assertThat(request.getDomRegOcupacion()).isEqualTo("1");
        assertThat(request.getCodDoc1()).isEqualTo("23");
        assertThat(request.getDescCod1()).isEqualTo("COMPROBANTE DE INGRESOS");
        assertThat(request.getCodDoc4()).isEqualTo("VK");
        assertThat(request.getDescCod4()).isEqualTo("ACTA DE NACIMIENTO");
    }

    @Test
    void shouldPreserveDocumentValuesWhenNoCheckboxSelectionExists() {
        AltaClienteRequestDto request = new AltaClienteRequestDto();
        request.setCodDoc1("A1");
        request.setDescCod1("DESC A1");
        request.setCodDoc2(null);
        request.setDescCod2("");

        MockHttpServletRequest httpRequest = new MockHttpServletRequest();

        normalizer.normalize(request, httpRequest);

        assertThat(request.getCodDoc1()).isEqualTo("A1");
        assertThat(request.getDescCod1()).isEqualTo("DESC A1");
        assertThat(request.getCodDoc2()).isEqualTo(" ");
        assertThat(request.getDescCod2()).isEqualTo(" ");
        assertThat(request.getCodDoc3()).isEqualTo(" ");
        assertThat(request.getDescCod3()).isEqualTo(" ");
        assertThat(request.getCodDoc4()).isEqualTo(" ");
        assertThat(request.getDescCod4()).isEqualTo(" ");
    }
}
