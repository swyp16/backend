package kr.moadream.wish.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class WishlistAuthTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void 로그인하지_않으면_401이다() {
        assertThat(mvc.get().uri("/v1/wish/items"))
                .hasStatus(HttpStatus.UNAUTHORIZED)
                .bodyJson().extractingPath("$.code").isEqualTo("UNAUTHORIZED");
        assertThat(mvc.post().uri("/v1/wish/items").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"헤드폰\",\"price\":1000}"))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }
}
