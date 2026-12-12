package kr.moadream.support.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.support.domain.Inquiry;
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

@RequestMapping("/v1/admin/inquiries")
interface InquiryAdminApi {

    @Operation(summary = "관리자 문의 목록", description = "정렬: created_at 내림차순, id 내림차순")
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    PageResponse<InquirySummaryResponse> list(@RequestParam(required = false) Inquiry.Status status,
            @RequestParam(required = false) Inquiry.Category category, @Valid @ParameterObject PageQuery query);

    @Operation(summary = "관리자 문의 상세")
    @ApiResponse(responseCode = "404", description = "INQUIRY_NOT_FOUND")
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    InquiryResponse get(@PathVariable String id);

    @Operation(summary = "관리자 문의 답변 등록")
    @ApiResponse(responseCode = "204", description = "답변 등록 완료")
    @ApiResponse(responseCode = "404", description = "INQUIRY_NOT_FOUND")
    @ApiResponse(responseCode = "409", description = "INQUIRY_ALREADY_ANSWERED")
    @PostMapping(path = "/{id}/answer", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void answer(@PathVariable String id, @Valid @RequestBody InquiryAnswerRequest request);
}
