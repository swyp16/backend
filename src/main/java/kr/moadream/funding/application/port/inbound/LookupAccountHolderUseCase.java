package kr.moadream.funding.application.port.inbound;

public interface LookupAccountHolderUseCase {

    /**
     * 받을 계좌의 예금주를 조회한다. 확인되면 조회 기록을 저장하고 그 ID를 준다.
     *
     * @throws AccountLookupInProgressException    같은 회원의 조회가 아직 끝나지 않았을 때
     * @throws AccountLookupLimitExceededException 오늘(KST) 조회 횟수를 다 썼을 때
     */
    AccountHolderLookupView lookup(String memberId, String bankCode, String accountNumber);
}
