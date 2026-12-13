package kr.moadream.funding.application.port.inbound;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.funding.domain.FundingStatus;
import kr.moadream.funding.domain.FundingType;

/** 백오피스 펀딩 관리용 조회. 아무것도 바꾸지 않는다. */
public interface ReadAdminFundingUseCase {

    /** 조건에 맞는 펀딩 한 페이지. 개설 시각 최신순, 같으면 id 내림차순이다. */
    PageResponse<Summary> search(Search search, PageQuery query);

    /** 없으면 404(FUNDING_NOT_FOUND)다. */
    Detail get(String fundingId);

    /**
     * 비었거나 null 인 조건으로는 거르지 않는다.
     *
     * @param q       앞뒤 공백을 뺀다. 펀딩 ID·참여코드와 정확히 같거나 받는 사람 이름에 들어 있으면 맞는다
     * @param status  지금 상태(마감 시각을 반영한 값)
     * @param ownerId 개설자 회원 ID
     */
    record Search(String q, FundingStatus status, FundingType type, String ownerId) {

        public Search {
            q = q == null ? "" : q.strip();
            ownerId = ownerId == null ? "" : ownerId.strip();
        }
    }

    /**
     * @param status   지금 상태. 저장된 상태에 마감 시각을 반영한다
     * @param endDate  마감일(KST)
     * @param openedAt 개설 시각
     */
    record Summary(String id, FundingType type, FundingStatus status, String recipientName, String ownerId,
            long goalAmount, LocalDate endDate, Instant openedAt) {
    }

    /**
     * @param canceledAt          취소 시각. 취소하지 않았으면 null
     * @param maskedAccountNumber 끝 4자리만 남기고 가린 계좌번호
     * @param maskedHolderName    첫 글자만 남기고 가린 예금주 이름
     * @param items               상품. 첫 상품이 대표 상품이다
     */
    record Detail(Summary funding, int extensionCount, Instant canceledAt, String participationCode,
            String bankCode, String maskedAccountNumber, String maskedHolderName, List<Item> items) {

        public Detail {
            items = List.copyOf(items);
        }
    }

    /** storeName, url 은 없으면 null 이다. */
    record Item(String name, long price, String storeName, String url) {
    }
}
