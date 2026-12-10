package kr.moadream.terms.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Hidden;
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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TermsAdminResponse registerTerms(@Valid @RequestBody TermsAdminRequest request);
}
