package kr.moadream.terms.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.terms.domain.TermsType;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

@Hidden
@RequestMapping(path = "/v1/admin/terms", produces = MediaType.APPLICATION_JSON_VALUE)
interface TermsAdminApi {

    @Operation(summary = "약관 새 버전 등록", description = "등록한 버전이 바로 그 종류의 지금 버전이 된다. "
            + "같은 종류를 동시에 등록해 한쪽이 거절되면 409 TERMS_CONFLICT다.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    TermsAdminResponse registerTerms(@Valid @RequestBody TermsAdminRequest request);

    @Operation(summary = "약관 버전 목록", description = "정렬: version 내림차순, id 내림차순. 원문은 넣지 않는다.")
    @GetMapping
    PageResponse<TermsAdminSummaryResponse> searchTerms(@Valid @ParameterObject PageQuery query,
            @RequestParam TermsType type);

    @Operation(summary = "약관 버전 하나", description = "원문을 포함한다. 없으면 404 TERMS_NOT_FOUND다.")
    @GetMapping("/{id}")
    TermsAdminDetailResponse getTerms(@PathVariable String id);
}
