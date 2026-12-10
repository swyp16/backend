package kr.moadream.terms.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Hidden
@RequestMapping(path = "/v1/admin/terms", produces = MediaType.APPLICATION_JSON_VALUE)
interface TermsAdminApi {

    @Operation(summary = "약관 새 버전 등록", description = "등록한 버전이 바로 그 종류의 지금 버전이 된다. "
            + "같은 종류를 동시에 등록해 한쪽이 거절되면 409 TERMS_CONFLICT다.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TermsAdminResponse registerTerms(@Valid @RequestBody TermsAdminRequest request);
}
