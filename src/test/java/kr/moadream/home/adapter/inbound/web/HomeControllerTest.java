package kr.moadream.home.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import java.time.Instant;
import java.util.List;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.wish.application.port.inbound.WishItemView;
import kr.moadream.wish.application.port.inbound.WishlistUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(HomeController.class)
class HomeControllerTest {

    static final String MEMBER = "Member000001";
    static final PageQuery TOP_3 = new PageQuery(0, 3);

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    WishlistUseCase wishlist;

    @Test
    void 위시는_4개_이상이어도_최근_3개만_조회하고_펀딩은_빈_배열이다() {
        given(wishlist.list(MEMBER, TOP_3)).willReturn(PageResponse.of(List.of(
                view("Wish00000004", "헤드폰", "products/a1.jpg", "https://api.test/images/products/a1.jpg"),
                view("Wish00000003", "커피 세트", null, null),
                view("Wish00000002", "침구 세트", null, null)), TOP_3, 4));

        var result = mvc.get().uri("/v1/home/summary").with(login()).exchange();

        assertThat(result).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"fundings":[],"wishItems":[
                  {"id":"Wish00000004","name":"헤드폰","price":1000,
                   "imageUrl":"https://api.test/images/products/a1.jpg"},
                  {"id":"Wish00000003","name":"커피 세트","price":1000,"imageUrl":null},
                  {"id":"Wish00000002","name":"침구 세트","price":1000,"imageUrl":null}]}""");
    }

    @Test
    void 위시리스트가_비면_둘_다_빈_배열이다() {
        given(wishlist.list(MEMBER, TOP_3)).willReturn(PageResponse.of(List.of(), TOP_3, 0));

        assertThat(mvc.get().uri("/v1/home/summary").with(login()))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("{\"fundings\":[],\"wishItems\":[]}");
    }

    private static WishItemView view(String id, String name, String imageKey, String imageUrl) {
        return new WishItemView(id, name, 1_000L, null, null, imageKey, imageUrl,
                Instant.parse("2026-12-03T01:02:03Z"));
    }

    private static RequestPostProcessor login() {
        return request -> {
            TestSecurityContextHolder.setAuthentication(
                    UsernamePasswordAuthenticationToken.authenticated(MEMBER, null, List.of()));
            return request;
        };
    }
}
