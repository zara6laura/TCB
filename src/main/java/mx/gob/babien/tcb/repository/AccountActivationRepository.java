package mx.gob.babien.tcb.repository;

import mx.gob.babien.tcb.dto.request.AccountActivationExternalRequestDto;
import mx.gob.babien.tcb.dto.response.AccountActivationResponseDto;

public interface AccountActivationRepository {
    AccountActivationResponseDto activateAccount(AccountActivationExternalRequestDto request);
}
