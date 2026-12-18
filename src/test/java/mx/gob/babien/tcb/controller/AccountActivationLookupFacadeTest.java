package mx.gob.babien.tcb.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import mx.gob.babien.tcb.dto.response.ClienteBusquedaResponseDto;
import mx.gob.babien.tcb.dto.response.ClienteEncontradoDto;
import mx.gob.babien.tcb.exception.BadRequestException;
import mx.gob.babien.tcb.service.ClienteBusquedaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountActivationLookupFacadeTest {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    @Mock
    private ClienteBusquedaService clienteBusquedaService;

    private AccountActivationLookupFacade facade;

    @BeforeEach
    void setUp() {
        facade = new AccountActivationLookupFacade(clienteBusquedaService, new AccountActivationLookupHelper());
    }

    @Test
    void shouldReturnErrorWhenIdInternaIsBlank() {
        AccountActivationLookupResult result = facade.lookup("CUENTA FÁCIL BIENESTAR", " ");

        assertThat(result.hasError()).isTrue();
        assertThat(result.message()).isEqualTo("Captura la Id. Interna para buscar al cliente.");
        assertThat(result.idInterna()).isEmpty();
    }

    @Test
    void shouldReturnSuccessWhenClientExists() {
        ClienteEncontradoDto cliente = new ClienteEncontradoDto();
        cliente.setNombre("JOSEFINA");
        cliente.setApePat("HERNANDEZ");
        cliente.setApeMat("");
        cliente.setCurp("HEXJ420317MVZRXS00");
        cliente.setFechaAlta("2011-04-22");
        ClienteBusquedaResponseDto response = new ClienteBusquedaResponseDto();
        response.setClientes(List.of(cliente));
        when(clienteBusquedaService.buscarCliente(any())).thenReturn(response);

        AccountActivationLookupResult result = facade.lookup("CUENTA FÁCIL BIENESTAR", "0010201925");

        assertThat(result.hasError()).isFalse();
        assertThat(result.idInterna()).isEqualTo("0010201925");
        assertThat(result.titular()).isEqualTo("JOSEFINA HERNANDEZ");
        assertThat(result.curp()).isEqualTo("HEXJ420317MVZRXS00");
        assertThat(result.fecha()).isEqualTo("2011-04-22");
    }

    @Test
    void shouldUseBadRequestMessageWhenServiceRejectsRequest() {
        when(clienteBusquedaService.buscarCliente(any())).thenThrow(new BadRequestException("CURP inválida"));

        AccountActivationLookupResult result = facade.lookup("CUENTA FÁCIL BIENESTAR", "0010201925");

        assertThat(result.hasError()).isTrue();
        assertThat(result.message()).isEqualTo("CURP inválida");
        assertThat(result.fecha()).isEqualTo(LocalDate.now().format(DATE_FORMATTER));
    }

    @Test
    void shouldIncludeServiceStatusWhenNoClientRecordsAreReturned() {
        ClienteBusquedaResponseDto response = new ClienteBusquedaResponseDto();
        response.setEstatus(0);
        response.setCodigo("SNTEA101");
        response.setMensaje("CONSULTA EXITOSA, NO HAY MAS DATOS");
        when(clienteBusquedaService.buscarCliente(any())).thenReturn(response);

        AccountActivationLookupResult result = facade.lookup("CUENTA FÁCIL BIENESTAR", "0010201925");

        assertThat(result.hasError()).isTrue();
        assertThat(result.message())
                .isEqualTo("BUCTENOM no devolvió registros: SNTEA101: CONSULTA EXITOSA, NO HAY MAS DATOS");
    }
}
