package kr.moadream.product.adapter.inbound.web;

import kr.moadream.product.application.port.inbound.LookupProductUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class ProductLookupController implements ProductLookupApi {

    private final LookupProductUseCase lookupProduct;

    ProductLookupController(LookupProductUseCase lookupProduct) {
        this.lookupProduct = lookupProduct;
    }

    @Override
    public ProductLookupResponse lookup(String url) {
        return ProductLookupResponse.from(lookupProduct.lookup(url));
    }
}
