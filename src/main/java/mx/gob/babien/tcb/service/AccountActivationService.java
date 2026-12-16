package mx.gob.babien.tcb.service;

import mx.gob.babien.tcb.dto.request.AccountActivationRequestDto;
import mx.gob.babien.tcb.dto.response.AccountActivationResponseDto;

public interface AccountActivationService {
    AccountActivationResponseDto activateAccount(AccountActivationRequestDto request);
}
