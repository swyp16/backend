package kr.moadream.product.domain;

/**
 * 쇼핑몰에서 읽은 상품. 상품명이 비었거나 가격이 0 이하면 불러온 것으로 보지 않는다.
 *
 * @param price 가격(원)
 * @param storeName 매장 이름. 모르면 null
 * @param imageUrl 쇼핑몰의 대표 이미지 주소. 없으면 null
 * @param url 상품 주소(추적 파라미터를 뺀 것)
 */
public record ShopProduct(String name, long price, String storeName, String imageUrl, String url) {

    public ShopProduct {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("상품명이 없다");
        }
        if (price <= 0) {
            throw new IllegalArgumentException("가격이 0 이하다: " + price);
        }
    }
}
