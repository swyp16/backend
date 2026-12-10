package kr.moadream.wish.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import java.time.Instant;
import java.util.List;
import kr.moadream.common.NotFoundException;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.wish.application.port.inbound.WishItemCommand;
import kr.moadream.wish.application.port.inbound.WishItemView;
import kr.moadream.wish.application.port.inbound.WishlistUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.test.context.TestSecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(WishlistController.class)
class WishlistControllerTest {

    static final String MEMBER = "Member000001";
    static final Instant ADDED_AT = Instant.parse("2026-12-03T01:02:03Z");
    static final String BODY = """
            {"name":"헤드폰","price":389000,"storeName":"사운드랩","url":"https://smartstore.naver.com/s/products/1",
             "imageKey":"products/a1.jpg"}""";
    static final WishItemCommand COMMAND = new WishItemCommand("헤드폰", 389_000L, "사운드랩",
            "https://smartstore.naver.com/s/products/1", "products/a1.jpg");
    static final WishItemView VIEW = new WishItemView("Wish00000001", "헤드폰", 389_000L, "사운드랩",
            "https://smartstore.naver.com/s/products/1", "products/a1.jpg", "https://api.test/images/products/a1.jpg",
            ADDED_AT);

    @Autowired
    MockMvcTester mvc;

    @MockitoBean
    WishlistUseCase wishlist;

    @Test
    void 내_위시리스트를_페이지로_준다() {
        WishItemView older = new WishItemView("Wish00000000", "머플러", 89_000L, null, null, null, null,
                Instant.parse("2026-12-01T00:00:00Z"));
        PageQuery query = new PageQuery(1, 2);
        given(wishlist.list(MEMBER, query)).willReturn(PageResponse.of(List.of(VIEW, older), query, 5));

        var result = mvc.get().uri("/v1/wish/items?page=1&size=2").with(login()).exchange();

        assertThat(result).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                {"items":[
                  {"id":"Wish00000001","name":"헤드폰","price":389000,"storeName":"사운드랩",
                   "url":"https://smartstore.naver.com/s/products/1","imageKey":"products/a1.jpg",
                   "imageUrl":"https://api.test/images/products/a1.jpg","createdAt":"2026-12-03T01:02:03.000000Z"},
                  {"id":"Wish00000000","name":"머플러","price":89000,"storeName":null,"url":null,"imageKey":null,
                   "imageUrl":null,"createdAt":"2026-12-01T00:00:00.000000Z"}],
                 "page":1,"size":2,"totalCount":5,"hasNext":true}""");
        assertThat(result).bodyJson().extractingPath("$.items[0].id").isEqualTo("Wish00000001");
    }

    @Test
    void 비어_있으면_빈_배열이다() {
        PageQuery query = new PageQuery(0, 20);
        given(wishlist.list(MEMBER, query)).willReturn(PageResponse.of(List.of(), query, 0));

        assertThat(mvc.get().uri("/v1/wish/items").with(login()))
                .hasStatusOk()
                .bodyJson().isStrictlyEqualTo("{\"items\":[],\"page\":0,\"size\":20,\"totalCount\":0,\"hasNext\":false}");
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "page=a"})
    void 페이지_범위를_벗어나면_400이다(String params) {
        assertThat(mvc.get().uri("/v1/wish/items?" + params).with(login()))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        then(wishlist).shouldHaveNoInteractions();
    }

    @Test
    void 상품을_담으면_201과_담은_상품을_준다() {
        given(wishlist.add(MEMBER, COMMAND)).willReturn(VIEW);

        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson().isLenientlyEqualTo("""
                        {"id":"Wish00000001","name":"헤드폰","price":389000,"imageKey":"products/a1.jpg",
                         "imageUrl":"https://api.test/images/products/a1.jpg","createdAt":"2026-12-03T01:02:03.000000Z"}""");
        then(wishlist).should().add(MEMBER, COMMAND);
    }

    @Test
    void 선택_항목은_빈_문자열이나_생략으로_보낸다() {
        given(wishlist.add(any(), any())).willReturn(VIEW);

        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"헤드폰\",\"price\":1,\"storeName\":\"\",\"url\":\"\",\"imageKey\":\"\"}"))
                .hasStatus(HttpStatus.CREATED);
        then(wishlist).should().add(MEMBER, new WishItemCommand("헤드폰", 1L, "", "", ""));

        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"헤드폰\",\"price\":1000000000}"))
                .hasStatus(HttpStatus.CREATED);
        then(wishlist).should().add(MEMBER, new WishItemCommand("헤드폰", 1_000_000_000L, null, null, null));
    }

    @Test
    void 이모지와_한글은_받는다() {
        given(wishlist.add(any(), any())).willReturn(VIEW);

        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"🎧 헤드폰 👨‍👩‍👧\",\"price\":1,\"storeName\":\"사운드랩 ✨\"}"))
                .hasStatus(HttpStatus.CREATED);
        then(wishlist).should().add(MEMBER, new WishItemCommand("🎧 헤드폰 👨‍👩‍👧", 1L, "사운드랩 ✨", null, null));
    }

    @Test
    void 아주_긴_imageKey도_400이다() {
        String key = "a/".repeat(100_000) + "a.jpg"; // 약 200KB

        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"헤드폰\",\"price\":1,\"imageKey\":\"" + key + "\"}"))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        then(wishlist).shouldHaveNoInteractions();
    }

    @Test
    void 링크는_대소문자를_가리지_않고_http와_https를_받는다() {
        given(wishlist.add(any(), any())).willReturn(VIEW);

        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"헤드폰\",\"price\":1,\"url\":\"HTTP://shop.example.com/p/1\"}"))
                .hasStatus(HttpStatus.CREATED);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "https://쇼핑.한국/상품/1",
        "https://smartstore.naver.com/s/products/1?NaPm=ct%3D1&tr=sl#REVIEW",
        "https://www.musinsa.com/products/1?utm_source=a@b",
        "https://shop.example.com:8443/p/1"
    })
    void 정상_링크는_받는다(String url) {
        given(wishlist.add(any(), any())).willReturn(VIEW);

        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"헤드폰\",\"price\":1,\"url\":\"" + url + "\"}"))
                .hasStatus(HttpStatus.CREATED);
    }

    @Test
    void 링크는_2048자까지_받는다() {
        given(wishlist.add(any(), any())).willReturn(VIEW);
        String prefix = "https://shop.example.com/p?q=";

        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"헤드폰\",\"price\":1,\"url\":\"" + prefix + "a".repeat(2048 - prefix.length())
                        + "\"}"))
                .hasStatus(HttpStatus.CREATED);
        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"헤드폰\",\"price\":1,\"url\":\"" + prefix + "a".repeat(2049 - prefix.length())
                        + "\"}"))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"name\":\" \",\"price\":1000}",
        "{\"price\":1000}",
        "{\"name\":\"헤드폰\",\"price\":0}",
        "{\"name\":\"헤드폰\"}",
        "{\"name\":\"헤드폰\",\"price\":1000000001}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"ftp://shop.example.com/p/1\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"shop.example.com/p/1\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"imageKey\":\"products//a.jpg\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"imageKey\":\"Products/A.JPG\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"imageKey\":\"https://shop.example.com/a.jpg\"}",
        "{\"name\":\"헤\\u0000드폰\",\"price\":1000}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"storeName\":\"사운드\\u0000랩\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https://shop.example.com/p/1\\u0000\"}",
        "{\"name\":\"헤\\u0085드폰\",\"price\":1000}",
        "{\"name\":\"헤드폰\\u202Egpj.exe\",\"price\":1000}",
        "{\"name\":\"헤\\u200E드폰\",\"price\":1000}",
        "{\"name\":\"헤\\u200F드폰\",\"price\":1000}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"storeName\":\"사운드\\u061C랩\"}",
        "{\"name\":\"\\u00A0\\u00A0\",\"price\":1000}",
        "{\"name\":\"\\u200B\\u3000\\u200D\",\"price\":1000}",
        "{\"name\":\" \\uFEFF \",\"price\":1000}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https://naver.com@evil.example/x\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"http://@\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"http://:80\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https://evil.example\\\\naver.com\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https://shop.example.com/p\\\\1\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https://shop.example.com/\\u202Egpj\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https://shop.example.com/\\u200F1\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"storeName\":\"\\u2066사운드랩\\u2069\"}",
        "{\"name\":\"\\ud800헤드폰\",\"price\":1000}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"storeName\":\"\\ud800\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https://shop.example.com/\\ud800\"}",
        "{\"name\":\"헤드폰\",\"price\":1.9}",
        "{\"name\":\"헤드폰\",\"price\":389000.99}",
        "{\"name\":\"헤드폰\",\"price\":1e3}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https://\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https:///\"}",
        "{\"name\":\"헤드폰\",\"price\":1000,\"url\":\"https://\\u3000\"}"
    })
    void 잘못된_요청은_400이다(String body) {
        var result = mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON).content(body)
                .exchange();
        assertThat(result).hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo("요청 값이 올바르지 않습니다.");
        assertThat(mvc.put().uri("/v1/wish/items/Wish00000001").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .hasStatus(HttpStatus.BAD_REQUEST);
        then(wishlist).shouldHaveNoInteractions();
    }

    @Test
    void 이름과_매장_이름이_너무_길면_400이다() {
        String name = "가".repeat(101);
        String storeName = "가".repeat(51);

        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"price\":1}"))
                .hasStatus(HttpStatus.BAD_REQUEST);
        assertThat(mvc.post().uri("/v1/wish/items").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"헤드폰\",\"price\":1,\"storeName\":\"" + storeName + "\"}"))
                .hasStatus(HttpStatus.BAD_REQUEST);
        then(wishlist).should(never()).add(any(), any());
    }

    @Test
    void 상품을_고치면_고친_상품을_준다() {
        given(wishlist.change(MEMBER, "Wish00000001", COMMAND)).willReturn(VIEW);

        assertThat(mvc.put().uri("/v1/wish/items/Wish00000001").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
                .hasStatusOk()
                .bodyJson().extractingPath("$.id").isEqualTo("Wish00000001");
        then(wishlist).should().change(MEMBER, "Wish00000001", COMMAND);
    }

    @Test
    void 찾을_수_없는_상품을_고치거나_빼면_404다() {
        given(wishlist.change(MEMBER, "Wish99999999", COMMAND)).willThrow(new NotFoundException());
        willThrow(new NotFoundException()).given(wishlist).remove(MEMBER, "Wish99999999");

        assertThat(mvc.put().uri("/v1/wish/items/Wish99999999").with(login()).contentType(MediaType.APPLICATION_JSON)
                .content(BODY))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
        assertThat(mvc.delete().uri("/v1/wish/items/Wish99999999").with(login()))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson().extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    @Test
    void 상품을_빼면_204다() {
        assertThat(mvc.delete().uri("/v1/wish/items/Wish00000001").with(login()))
                .hasStatus(HttpStatus.NO_CONTENT);
        then(wishlist).should().remove(MEMBER, "Wish00000001");
    }

    @Test
    void mock은_예시_네_개를_주고_담은_값을_그대로_돌려준다() {
        WishlistMockController mock = new WishlistMockController();

        assertThat(mock.list(MEMBER, new PageQuery(null, null)).items()).extracting(WishItemResponse::id)
                .containsExactly("Mock0Wish002", "Mock0Wish004", "Mock0Wish005", "Mock0Wish001");
        PageResponse<WishItemResponse> second = mock.list(MEMBER, new PageQuery(1, 3));
        assertThat(second.items()).extracting(WishItemResponse::id).containsExactly("Mock0Wish001");
        assertThat(second.totalCount()).isEqualTo(4);
        assertThat(second.hasNext()).isFalse();
        WishItemResponse added = mock.add(MEMBER,
                new WishItemRequest(" 헤드폰 ", 389_000L, "", "https://shop.example.com/p/1", "products/mock.jpg"));
        assertThat(added.name()).isEqualTo("헤드폰");
        assertThat(added.price()).isEqualTo(389_000L);
        assertThat(added.storeName()).isNull();
        assertThat(added.imageUrl()).isEqualTo("https://example.com/images/products/mock.jpg");
        assertThat(mock.change(MEMBER, "Wish00000001",
                new WishItemRequest("머플러", 1L, null, null, null)).id()).isEqualTo("Wish00000001");
        assertThat(mock.change(MEMBER, "Mock0Wish002",
                new WishItemRequest("헤드폰", 1L, null, null, null)).storeName()).isEqualTo("사운드랩");
        assertThat(mock.change(MEMBER, "Mock0Wish001",
                new WishItemRequest("머플러", 1L, "다른 매장", null, null)).storeName()).isEqualTo("무신사");
    }

    /** 필터를 끄면 요청 후처리기의 인증이 쓰이지 않아서 TestSecurityContextHolder 에 직접 넣는다. */
    private static RequestPostProcessor login() {
        return request -> {
            TestSecurityContextHolder.setAuthentication(
                    UsernamePasswordAuthenticationToken.authenticated(MEMBER, null, List.of()));
            return request;
        };
    }
}
