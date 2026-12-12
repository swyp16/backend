package kr.moadream.funding.application.port.inbound;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import kr.moadream.common.Policy;
import kr.moadream.funding.domain.FundingType;

public interface OpenFundingUseCase {

    Result open(String memberId, Command command);

    record Command(String lookupId, FundingType type, String recipientName, List<String> wishItemIds,
            List<Item> items, Long goalAmount, boolean goalConfirmed, LocalDate endDate) {

        /** 유형별로 필요한 필드만 왔는지 본다. 저장된 리소스를 읽기 전에 부른다. */
        public void validateShape() {
            boolean validItems = switch (type) {
                case MY_WISH -> recipientName == null && items == null && wishItemIds != null && !wishItemIds.isEmpty()
                        && new HashSet<>(wishItemIds).size() == wishItemIds.size();
                case SURPRISE -> recipientName != null && !recipientName.isBlank() && wishItemIds == null
                        && items != null && !items.isEmpty();
            };
            if (!validItems) {
                throw FundingOpeningException.invalid();
            }
        }

        /** 목표 금액 확인과 마감일(KST 오늘부터 최대 6개월)을 본다. 조회 기록·위시 상품 소유 확인 뒤에 부른다. */
        public void validateSchedule(LocalDate today) {
            if (!goalConfirmed || endDate.isBefore(today) || endDate.isAfter(today.plus(Policy.FUNDING_MAX_PERIOD))) {
                throw FundingOpeningException.invalid();
            }
        }

        public long resolveGoalAmount(List<Item> selectedItems) {
            long amount;
            try {
                amount = goalAmount != null ? goalAmount
                        : selectedItems.stream().mapToLong(Item::price).reduce(0, Math::addExact);
            } catch (ArithmeticException e) {
                throw FundingOpeningException.invalid();
            }
            if (amount < Policy.GOAL_MIN_AMOUNT) {
                throw FundingOpeningException.invalid();
            }
            return amount;
        }
    }

    record Item(String name, long price, String storeName, String url, String imageKey) {
    }

    record Result(String fundingId, String participationCode, String recipientName) {
    }
}
