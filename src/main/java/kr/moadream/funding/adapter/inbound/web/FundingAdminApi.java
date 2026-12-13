package kr.moadream.funding.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Hidden
@RequestMapping(path = "/v1/admin/fundings", produces = MediaType.APPLICATION_JSON_VALUE)
interface FundingAdminApi {

    @Operation(description = "정렬: created_at 내림차순, id 내림차순")
    @GetMapping
    PageResponse<FundingAdminSummaryResponse> search(
            @Valid @ParameterObject PageQuery query,
            @RequestParam(defaultValue = "") @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String q,
            @RequestParam(required = false) FundingStatus status,
            @RequestParam(required = false) FundingType type,
            @RequestParam(defaultValue = "") @Size(max = 12) @Pattern(regexp = "\\P{Cc}*") String ownerId);

    @GetMapping("/{id}")
    FundingAdminDetailResponse get(@PathVariable String id);
}
