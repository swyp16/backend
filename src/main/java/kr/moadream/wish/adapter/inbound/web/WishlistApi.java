package kr.moadream.wish.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kr.moadream.common.LoginMemberId;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(name = "위시리스트")
@RequestMapping("/v1/wish/items")
public interface WishlistApi {

    @Operation(summary = "내 위시리스트",
            description = "담은 상품을 한 페이지씩 준다(B02). 담은 상품이 없으면 items 가 빈 배열이다(B02-E).\n\n"
                    + "정렬: created_at 내림차순(최근에 담은 것부터), id 내림차순")
    @GetMapping
    PageResponse<WishItemResponse> list(@LoginMemberId String memberId, @Valid @ParameterObject PageQuery query);

    @Operation(summary = "상품 담기",
            description = "상품을 위시리스트에 담는다(B02-1, B02-2, B02-3). 상품명 1~100자, 가격 1원~10억 원은 필수다. "
                    + "매장 이름(50자 이하), 상품 링크(호스트가 있고 userinfo 가 없는 http·https, 2048자 이하), 사진은 선택이고 "
                    + "비우거나 빈 문자열로 보낸다. "
                    + "사진은 상품 정보 불러오기나 사진 올리기에서 받은 imageKey 를 보낸다. "
                    + "탈퇴한 회원이면 404 MEMBER_NOT_FOUND 다.")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    WishItemResponse add(@LoginMemberId String memberId, @Valid @RequestBody WishItemRequest request);

    @Operation(summary = "상품 수정",
            description = "상품명·가격·링크·사진을 모두 보낸 값으로 바꾼다(B02-4). 보내지 않은 링크·사진은 지워진다. "
                    + "매장 이름은 수정으로 바뀌지 않는다(storeName 을 보내도 무시한다). "
                    + "규칙은 상품 담기와 같다. 없는 상품과 다른 회원의 상품은 같은 404 NOT_FOUND 다. "
                    + "탈퇴한 회원이면 404 MEMBER_NOT_FOUND 다.")
    @PutMapping("/{itemId}")
    WishItemResponse change(@LoginMemberId String memberId, @PathVariable String itemId,
            @Valid @RequestBody WishItemRequest request);

    @Operation(summary = "상품 삭제",
            description = "위시리스트에서 상품을 뺀다(B02-4D). 없는 상품과 다른 회원의 상품은 같은 404 NOT_FOUND 다. "
                    + "탈퇴한 회원이면 404 MEMBER_NOT_FOUND 다.")
    @DeleteMapping("/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@LoginMemberId String memberId, @PathVariable String itemId);
}
