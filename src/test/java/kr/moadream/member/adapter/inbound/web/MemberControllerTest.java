package kr.moadream.member.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import kr.moadream.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class MemberControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    EntityManager entityManager;

    @Autowired
    TransactionTemplate transaction;

    String memberId = "Member0Test1";

    @BeforeEach
    void setUp() {
        // JPA를 거치지 않고 넣어야 테스트 트랜잭션 안에서 바꾼 탈퇴 상태가 그대로 읽힌다.
        jdbc.update("INSERT INTO members (id, provider, provider_user_id, email, name, terms_agreed_at, created_at,"
                + " updated_at) VALUES (?, 'GOOGLE', 'member-controller-test', 'yuna@example.com', '김유나', now(),"
                + " now(), now())", memberId);
    }

    @Test
    void 이름을_바꾸면_앞뒤_공백을_빼고_저장하고_이메일은_그대로다() throws Exception {
        mvc.perform(rename(memberId, "{\"name\": \"  유나킴  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(memberId))
                .andExpect(jsonPath("$.name").value("유나킴"))
                .andExpect(jsonPath("$.email").value("yuna@example.com"));

        mvc.perform(get("/v1/members/me").with(loginAs(memberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("유나킴"));
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT name FROM members WHERE id = ?", String.class, memberId))
                .isEqualTo("유나킴");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\": null}", "{\"name\": \"\"}", "{\"name\": \"   \"}",
            "{\"name\": \"\\u3000\"}", "{\"name\": \"가나다라마바사아자차카타파하가나다라마바사\"}",
            "{\"name\": \"  가나다라마바사아자차카타파하가나다라마  \"}",
            "{\"name\": \"a\\u0000b\"}", "{\"name\": \"\\ud800\"}", "{\"name\": \"유\\ud800나\"}",
            "{\"name\": \"\\u3164\"}", "{\"name\": \"\\u00a0\"}", "{\"name\": \"\\u200b\"}",
            "{\"name\": \"\\ufeff\"}", "{\"name\": \"\\u2800\"}", "{\"name\": \"유\\u202e나\"}",
            "{\"name\": \"유\\u2028나\"}", "{\"name\": \"유\\u2029나\"}", "{\"name\": \"유\\u2067나\"}",
            "{\"name\": \"\\u2028\"}", "{\"name\": \"\\u115f\"}", "{\"name\": \"\\u1160\"}", "{\"name\": \"\\uffa0\"}",
            "{\"name\": \"유\\n나\"}", "{\"name\": \"유\\u0007나\"}"})
    void 이름이_비거나_쓸_수_없는_글자가_있으면_400이고_바꾸지_않는다(String body) throws Exception {
        mvc.perform(rename(memberId, body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT name FROM members WHERE id = ?", String.class, memberId))
                .isEqualTo("김유나");
    }

    @ParameterizedTest
    @ValueSource(strings = {"\u3164", "\u00a0", "유\n나"})
    void 예전_규칙으로_저장된_이름도_읽고_정상_이름으로만_고칠_수_있다(String storedName) throws Exception {
        jdbc.update("UPDATE members SET name = ? WHERE id = ?", storedName, memberId);

        mvc.perform(get("/v1/members/me").with(loginAs(memberId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(storedName));
        mvc.perform(rename(memberId, "{\"name\": \"\\u3164\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(rename(memberId, "{\"name\": \"유나\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("유나"));
    }

    @Test
    void 요청_검증_실패와_이름_규칙_위반은_detail로만_구분된다() throws Exception {
        mvc.perform(rename(memberId, "{\"name\": \"\"}"))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.detail").value("요청 값이 올바르지 않습니다."));
        mvc.perform(rename(memberId, "{\"name\": \"a\\u0000b\"}"))
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.detail").value("쓸 수 없는 이름입니다."));
    }

    @Test
    void ZWJ로_이은_이모지_이름은_받는다() throws Exception {
        mvc.perform(rename(memberId, "{\"name\": \"유나\\ud83d\\udc69\\u200d\\ud83d\\udcbb\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("유나\uD83D\uDC69\u200D\uD83D\uDCBB"));
    }

    @Test
    void 탈퇴한_회원은_404다() throws Exception {
        jdbc.update("UPDATE members SET withdrawn_at = now() WHERE id = ?", memberId);

        mvc.perform(rename(memberId, "{\"name\": \"유나킴\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
        mvc.perform(get("/v1/members/me").with(loginAs(memberId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MEMBER_NOT_FOUND"));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void 탈퇴_처리가_회원_행을_잡고_있으면_끝나기를_기다렸다가_404다() throws Exception {
        try {
            CountDownLatch locked = new CountDownLatch(1);
            CompletableFuture<Void> withdraw = CompletableFuture.runAsync(() -> transaction.executeWithoutResult(tx -> {
                jdbc.queryForObject("SELECT id FROM members WHERE id = ? FOR UPDATE", String.class, memberId);
                locked.countDown();
                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                jdbc.update("UPDATE members SET withdrawn_at = now() WHERE id = ?", memberId);
            }));
            assertThat(locked.await(10, TimeUnit.SECONDS)).isTrue();

            mvc.perform(rename(memberId, "{\"name\": \"유나킴\"}"))
                    .andExpect(status().isNotFound());
            withdraw.get(10, TimeUnit.SECONDS);
            assertThat(jdbc.queryForObject("SELECT name FROM members WHERE id = ?", String.class, memberId))
                    .isEqualTo("김유나");
        } finally {
            jdbc.update("TRUNCATE TABLE members CASCADE");
        }
    }

    @Test
    void 로그인하지_않으면_401이다() throws Exception {
        mvc.perform(patch("/v1/members/me").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"유나킴\"}"))
                .andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder rename(String memberId, String body) {
        return patch("/v1/members/me").with(loginAs(memberId))
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static RequestPostProcessor loginAs(String memberId) {
        return authentication(UsernamePasswordAuthenticationToken.authenticated(memberId, null, List.of()));
    }
}
