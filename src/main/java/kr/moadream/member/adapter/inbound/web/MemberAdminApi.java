package kr.moadream.member.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase;
import kr.moadream.member.domain.SocialProvider;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

@Hidden
@RequestMapping(path = "/v1/admin/members", produces = MediaType.APPLICATION_JSON_VALUE)
interface MemberAdminApi {

    @Operation(description = "정렬: created_at 내림차순, id 내림차순")
    @GetMapping
    PageResponse<MemberAdminResponse> search(
            @Valid @ParameterObject PageQuery query,
            @RequestParam(defaultValue = "") @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String q,
            @RequestParam(required = false) SocialProvider provider,
            @RequestParam(required = false) ReadAdminMemberUseCase.Status status);

    @GetMapping("/counts")
    MemberAdminCountsResponse counts(
            @RequestParam(defaultValue = "") @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String q,
            @RequestParam(required = false) SocialProvider provider);

    @GetMapping("/{id}")
    MemberAdminResponse get(@PathVariable String id);

    @PostMapping("/{id}/withdraw")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void withdraw(@PathVariable String id);
}
