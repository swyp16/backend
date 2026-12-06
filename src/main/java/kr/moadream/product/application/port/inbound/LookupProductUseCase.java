package kr.moadream.product.application.port.inbound;

public interface LookupProductUseCase {

    /** 상품 링크로 상품 정보를 불러온다. 불러오지 못하면 {@link ProductLookupResult#MANUAL}이다. */
    ProductLookupResult lookup(String url);
}
