package mx.gob.babien.tcb.service;

import mx.gob.babien.tcb.dto.request.AccountActivationExternalRequestDto;
import mx.gob.babien.tcb.dto.request.AccountActivationRequestDto;
import mx.gob.babien.tcb.dto.response.AccountActivationResponseDto;
import mx.gob.babien.tcb.repository.AccountActivationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AccountActivationServiceImpl implements AccountActivationService {
    private final AccountActivationRepository accountActivationRepository;
    private final String idUsuario;

    public AccountActivationServiceImpl(
            AccountActivationRepository accountActivationRepository,
            @Value("${app.onboarding.alta-cliente.id-usuario:N166Q014}") String idUsuario
    ) {
        this.accountActivationRepository = accountActivationRepository;
        this.idUsuario = idUsuario;
    }

    @Override
    public AccountActivationResponseDto activateAccount(AccountActivationRequestDto request) {
        AccountActivationExternalRequestDto externalRequest = new AccountActivationExternalRequestDto(
                idUsuario,
                request.getNumSucursal().trim(),
                request.getIdInterno().trim(),
                request.getIdTrfa().trim()
        );
        return accountActivationRepository.activateAccount(externalRequest);
    }
}
