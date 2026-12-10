package kr.moadream.common.paging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.validation.Valid;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@AutoConfigureMockMvc(addFilters = false)
@WebMvcTest(controllers = PageQueryTest.ListController.class)
@Import(PageQueryTest.ListController.class)
class PageQueryTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void 파라미터가_없으면_page_0_size_20이다() {
        assertThat(mvc.get().uri("/test/items").exchange()).hasStatusOk()
                .bodyJson().isEqualTo("""
                        {"items": ["a"], "page": 0, "size": 20, "totalCount": 45, "hasNext": true}
                        """, JsonCompareMode.STRICT);
    }

    @Test
    void hasNext는_이번_페이지_뒤에_항목이_남았는지다() {
        assertThat(PageResponse.of(List.of("a"), new PageQuery(1, 20), 45).hasNext()).isTrue();
        assertThat(PageResponse.of(List.of("a", "b", "c", "d", "e"), new PageQuery(2, 20), 45).hasNext()).isFalse();
        assertThat(PageResponse.of(List.of(), new PageQuery(9, 20), 45).hasNext()).isFalse();
        assertThat(PageResponse.of(List.of(), new PageQuery(null, null), 0).hasNext()).isFalse();
    }

    @Test
    void 빈_값은_기본값이고_정의하지_않은_파라미터는_무시한다() {
        assertThat(mvc.get().uri("/test/items?page=&size=&sort=id,desc").exchange()).hasStatusOk()
                .bodyJson().isEqualTo("""
                        {"items": ["a"], "page": 0, "size": 20, "totalCount": 45, "hasNext": true}
                        """, JsonCompareMode.STRICT);
    }

    @Test
    void 직접_만들어도_범위_밖이면_예외다() {
        for (int[] invalid : new int[][] {{-1, 20}, {0, 0}, {0, 101}}) {
            assertThatThrownBy(() -> new PageQuery(invalid[0], invalid[1]))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void items가_size보다_많으면_예외다() {
        assertThatThrownBy(() -> PageResponse.of(List.of("a", "b"), new PageQuery(0, 1), 2))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 최대_크기_100은_허용한다() {
        assertThat(mvc.get().uri("/test/items?size=100").exchange()).hasStatusOk()
                .bodyJson().extractingPath("$.size").isEqualTo(100);
    }

    @Test
    void 범위_밖이면_400_ProblemDetail이다() {
        for (String query : List.of("page=-1", "size=0", "size=101", "size=1000000")) {
            assertThat(mvc.get().uri("/test/items?" + query).exchange()).as(query)
                    .hasStatus(400)
                    .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                    .bodyJson().satisfies(
                            json -> assertThat(json).extractingPath("$.code").isEqualTo("BAD_REQUEST"),
                            json -> assertThat(json).extractingPath("$.detail").isEqualTo("요청 값이 올바르지 않습니다."));
        }
    }

    @Test
    void 숫자가_아니면_400_ProblemDetail이다() {
        for (String query : List.of("page=abc", "size=1.5")) {
            assertThat(mvc.get().uri("/test/items?" + query).exchange()).as(query)
                    .hasStatus(400)
                    .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                    .bodyJson().extractingPath("$.code").isEqualTo("BAD_REQUEST");
        }
    }

    @Test
    void 큰_page도_offset이_넘치지_않는다() {
        assertThat(new PageQuery(Integer.MAX_VALUE, 100).offset()).isEqualTo(Integer.MAX_VALUE * 100L);
    }

    @RestController
    static class ListController {

        @GetMapping("/test/items")
        PageResponse<String> list(@Valid @ParameterObject PageQuery query) {
            return PageResponse.of(List.of("a"), query, 45);
        }
    }
}
