package kr.moadream.support.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import kr.moadream.common.Policy;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(name = "고객 문의", description = "탈퇴한 회원의 요청은 404 MEMBER_NOT_FOUND로 응답합니다.")
@RequestMapping("/v1/support/inquiries")
interface InquiryApi {

    @Operation(summary = "문의 등록",
            description = "로그인이 필요합니다. 유형, 공백이 아닌 제목과 내용이 필수입니다. 내용은 최대 "
                    + Policy.INQUIRY_MAX_LENGTH + "자입니다. 등록 직후 상태는 WAITING(답변 대기)입니다.")
    @ApiResponse(responseCode = "201", description = "문의 등록 완료", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "요청 값이 올바르지 않음 (BAD_REQUEST)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InquiryResponse create(@LoginMemberId String memberId, @Valid @RequestBody InquiryRequest request);

    @Operation(summary = "내 문의 목록",
            description = "로그인이 필요합니다. 문의가 없거나 페이지가 범위를 벗어나면 items가 빈 배열입니다.\n\n"
                    + "정렬: created_at 내림차순, id 내림차순")
    @GetMapping
    PageResponse<InquirySummaryResponse> list(@LoginMemberId String memberId, @Valid @ParameterObject PageQuery query);

    @Operation(summary = "내 문의 상세",
            description = "로그인이 필요합니다. ANSWERED(답변 완료)인 문의의 답변과 답변 시각을 제공합니다. "
                    + "mock 예시 ID는 MockInquiry1(대기), MockInquiry2(완료)입니다.")
    @ApiResponse(responseCode = "404", description = "없는 문의 또는 다른 회원의 문의 (NOT_FOUND)")
    @ApiResponse(responseCode = "200", description = "문의 상세", useReturnTypeSchema = true)
    @GetMapping("/{inquiryId}")
    InquiryResponse get(@LoginMemberId String memberId, @PathVariable String inquiryId);

    @Operation(summary = "내 문의 삭제", description = "로그인이 필요합니다. 답변 대기 중인 내 문의만 삭제합니다.")
    @ApiResponse(responseCode = "404", description = "없는 문의 또는 다른 회원의 문의 (NOT_FOUND)")
    @ApiResponse(responseCode = "409", description = "답변이 완료된 문의 (INQUIRY_ALREADY_ANSWERED)")
    @ApiResponse(responseCode = "204", description = "문의 삭제 완료")
    @DeleteMapping("/{inquiryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@LoginMemberId String memberId, @PathVariable String inquiryId);
}
