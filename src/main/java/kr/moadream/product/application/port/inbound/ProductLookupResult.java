package kr.moadream.product.application.port.inbound;

/**
 * 상품 정보 불러오기 결과. {@code found}가 false 면 나머지는 모두 null 이다.
 *
 * @param imageKey 저장한 대표 이미지. 이미지를 못 가져왔으면 null
 * @param imageUrl imageKey 의 주소
 */
public record ProductLookupResult(
        boolean found, String name, Long price, String storeName, String imageKey, String imageUrl, String url) {

    public static final ProductLookupResult MANUAL = new ProductLookupResult(false, null, null, null, null, null, null);
}
