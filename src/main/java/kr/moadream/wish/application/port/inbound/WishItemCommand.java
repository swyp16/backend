package kr.moadream.wish.application.port.inbound;

/**
 * 담거나 고칠 상품 내용.
 *
 * @param price 가격(원)
 * @param storeName 매장 이름. 선택
 * @param url 상품 링크. 선택
 * @param imageKey 상품 사진. 상품 정보 불러오기나 사진 올리기에서 받은 key. 선택
 */
public record WishItemCommand(String name, long price, String storeName, String url, String imageKey) {
}
