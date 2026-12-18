package mx.gob.babien.tcb.controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import mx.gob.babien.tcb.dto.response.ClienteBusquedaResponseDto;
import mx.gob.babien.tcb.dto.response.ClienteEncontradoDto;
import mx.gob.babien.tcb.exception.BadRequestException;
import mx.gob.babien.tcb.exception.ServiceIntegrationException;
import mx.gob.babien.tcb.service.ClienteBusquedaService;
import org.springframework.stereotype.Component;

@Component
public class AccountActivationLookupFacade {
    private static final DateTimeFormatter ACCOUNT_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final ClienteBusquedaService clienteBusquedaService;
    private final AccountActivationLookupHelper accountActivationLookupHelper;

    public AccountActivationLookupFacade(
            ClienteBusquedaService clienteBusquedaService,
            AccountActivationLookupHelper accountActivationLookupHelper
    ) {
        this.clienteBusquedaService = clienteBusquedaService;
        this.accountActivationLookupHelper = accountActivationLookupHelper;
    }

    public AccountActivationLookupResult initialState(String rawTipoCuenta) {
        return new AccountActivationLookupResult(
                accountActivationLookupHelper.resolveAllowedAccountType(rawTipoCuenta),
                "",
                "",
                "",
                getTodayDate(),
                "",
                false
        );
    }

    public AccountActivationLookupResult invalidInput(String rawTipoCuenta, String message) {
        return new AccountActivationLookupResult(
                accountActivationLookupHelper.resolveAllowedAccountType(rawTipoCuenta),
                "",
                "",
                "",
                getTodayDate(),
                message,
                true
        );
    }

    public AccountActivationLookupResult lookup(String rawTipoCuenta, String rawIdCte) {
        String resolvedTipoCuenta = accountActivationLookupHelper.resolveAllowedAccountType(rawTipoCuenta);
        String normalizedIdCte = accountActivationLookupHelper.normalizeLookupValue(rawIdCte);
        String todayDate = getTodayDate();

        if (normalizedIdCte.isBlank()) {
            return new AccountActivationLookupResult(
                    resolvedTipoCuenta,
                    "",
                    "",
                    "",
                    todayDate,
                    "Captura la Id. Interna para buscar al cliente.",
                    true
            );
        }

        try {
            ClienteBusquedaResponseDto response = clienteBusquedaService.buscarCliente(
                    accountActivationLookupHelper.buildBuscarClienteRequest(normalizedIdCte)
            );
            List<ClienteEncontradoDto> clientes = response == null || response.getClientes() == null
                    ? List.of()
                    : response.getClientes();
            if (clientes.isEmpty()) {
                return new AccountActivationLookupResult(
                        resolvedTipoCuenta,
                        normalizedIdCte,
                        "",
                        "",
                        todayDate,
                        buildNoResultsMessage(response),
                        true
                );
            }

            ClienteEncontradoDto cliente = clientes.get(0);
            return new AccountActivationLookupResult(
                    resolvedTipoCuenta,
                    normalizedIdCte,
                    accountActivationLookupHelper.buildTitular(cliente),
                    accountActivationLookupHelper.normalizeLookupValue(cliente.getCurp()),
                    accountActivationLookupHelper.resolveFecha(cliente, todayDate),
                    "Datos del cliente cargados.",
                    false
            );
        } catch (BadRequestException exception) {
            String resolvedMessage = accountActivationLookupHelper.normalizeLookupValue(exception.getMessage());
            return new AccountActivationLookupResult(
                    resolvedTipoCuenta,
                    normalizedIdCte,
                    "",
                    "",
                    todayDate,
                    resolvedMessage.isBlank() ? "No fue posible consultar el cliente." : resolvedMessage,
                    true
            );
        } catch (ServiceIntegrationException exception) {
            return new AccountActivationLookupResult(
                    resolvedTipoCuenta,
                    normalizedIdCte,
                    "",
                    "",
                    todayDate,
                    "No fue posible consultar el cliente.",
                    true
            );
        }
    }

    private String buildNoResultsMessage(ClienteBusquedaResponseDto response) {
        if (response == null) {
            return "BUCTENOM no devolvió una respuesta.";
        }

        String codigo = accountActivationLookupHelper.normalizeLookupValue(response.getCodigo());
        String mensaje = accountActivationLookupHelper.normalizeLookupValue(response.getMensaje());
        String detalle = codigo.isBlank() ? mensaje : codigo + (mensaje.isBlank() ? "" : ": " + mensaje);
        if (!detalle.isBlank()) {
            return "BUCTENOM no devolvió registros: " + detalle;
        }
        return "BUCTENOM respondió sin registros (estatus " + response.getEstatus() + ").";
    }

    private String getTodayDate() {
        return LocalDate.now().format(ACCOUNT_DATE_FORMATTER);
    }
}
