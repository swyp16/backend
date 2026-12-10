package kr.moadream.member.adapter.outbound.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.common.paging.PageQuery;
import kr.moadream.common.paging.PageResponse;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.AdminMember;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.Search;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.Status;
import kr.moadream.member.application.port.inbound.ReadAdminMemberUseCase.StatusCounts;
import kr.moadream.member.application.port.outbound.AdminMemberPort;
import kr.moadream.member.domain.SocialProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class AdminMemberPersistenceAdapterTest {

    private static final Instant T0 = Instant.parse("2026-12-01T00:00:00Z");
    private static final PageQuery FIRST_PAGE = new PageQuery(0, 20);

    @Autowired
    AdminMemberPort members;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.update("TRUNCATE TABLE members CASCADE");
    }

    @Test
    void 이름과_이메일은_대소문자를_무시하고_부분_일치하며_회원_ID는_정확히_일치해야_찾는다() {
        insertFixture();

        assertThat(ids(search("유나"))).containsExactly("member000004", "member000001");
        assertThat(ids(search("  유나  "))).containsExactly("member000004", "member000001");
        assertThat(ids(search("MINHO@NAVER"))).containsExactly("member000002");
        assertThat(ids(search("member000001"))).containsExactly("member000001");
        assertThat(ids(search("member00000"))).isEmpty();
        assertThat(ids(search("MEMBER000001"))).isEmpty();
        assertThat(ids(search("   "))).hasSize(4);

        insert("memberEng001", SocialProvider.GOOGLE, "Yuna Kim", "kim@gmail.com", T0.plusSeconds(300), null);
        assertThat(ids(search("yuna"))).containsExactly("memberEng001", "member000001");
    }

    @Test
    void 와일드카드와_이스케이프_문자는_글자_그대로_찾는다() {
        Map<String, String> idByChar = Map.of("\\", "memberWild01", "%", "memberWild02", "_", "memberWild03",
                "!", "memberWild04");
        idByChar.forEach((c, id) -> insert(id, SocialProvider.NAVER, "a" + c + "b", null, T0, null));

        idByChar.forEach((c, id) -> assertThat(ids(search(c))).as(c).containsExactly(id));
    }

    @Test
    void 가입_경로와_상태로_거르고_전체_건수는_모든_조건을_적용한_수다() {
        insertFixture();

        assertThat(ids(members.search(new Search("", SocialProvider.KAKAO), null, FIRST_PAGE)))
                .containsExactly("member000004", "member000001");
        assertThat(ids(members.search(new Search("", null), Status.WITHDRAWN, FIRST_PAGE)))
                .containsExactly("member000003");
        assertThat(ids(members.search(new Search("", null), Status.ACTIVE, FIRST_PAGE)))
                .containsExactly("member000004", "member000002", "member000001");

        assertThat(members.search(new Search("", null), null, FIRST_PAGE).totalCount()).isEqualTo(4);
        assertThat(members.search(new Search("", null), Status.ACTIVE, FIRST_PAGE).totalCount()).isEqualTo(3);
        assertThat(members.search(new Search("유나", null), Status.ACTIVE, FIRST_PAGE).totalCount()).isEqualTo(2);
        PageResponse<AdminMember> googleActive = members.search(new Search("", SocialProvider.GOOGLE), Status.ACTIVE,
                FIRST_PAGE);
        assertThat(googleActive.items()).isEmpty();
        assertThat(googleActive.totalCount()).isZero();
    }

    @Test
    void 상태별_건수는_검색어와_가입_경로만_적용한다() {
        insertFixture();

        assertThat(members.countByStatus(new Search("", null))).isEqualTo(new StatusCounts(3, 1));
        assertThat(members.countByStatus(new Search("  유나 ", null))).isEqualTo(new StatusCounts(2, 0));
        assertThat(members.countByStatus(new Search("", SocialProvider.GOOGLE))).isEqualTo(new StatusCounts(0, 1));
        assertThat(members.countByStatus(new Search("", SocialProvider.KAKAO))).isEqualTo(new StatusCounts(2, 0));
        assertThat(members.countByStatus(new Search("%", null))).isEqualTo(new StatusCounts(0, 0));
    }

    @Test
    void 가입_시각_최신순으로_정렬하고_같으면_ID_내림차순이다() {
        insertFixture();
        insert("sameTime000A", SocialProvider.NAVER, "같은시각", null, T0.plusSeconds(60), null);
        insert("aSameTime00Z", SocialProvider.NAVER, "같은시각", null, T0.plusSeconds(60), null);

        assertThat(ids(members.search(new Search("", null), null, FIRST_PAGE))).containsExactly(
                "member000004", "member000003", "member000002", "sameTime000A", "member000001", "aSameTime00Z");
    }

    @Test
    void 한_페이지씩_읽고_경계에서_빠지거나_겹치는_회원이_없으며_마지막_페이지_뒤는_빈_목록이다() {
        List<String> all = new ArrayList<>();
        for (int i = 0; i < 23; i++) {
            String id = "member%06d".formatted(i);
            // 일곱 명씩 가입 시각이 같아서 페이지 경계가 같은 시각 안에 떨어진다.
            insert(id, SocialProvider.KAKAO, "회원" + i, null, T0.plusSeconds(60L * (i / 7)), null);
            all.add(id);
        }
        all.sort(Comparator.reverseOrder());

        PageResponse<AdminMember> first = members.search(new Search("", null), null, FIRST_PAGE);
        PageResponse<AdminMember> second = members.search(new Search("", null), null, new PageQuery(1, 20));
        PageResponse<AdminMember> beyond = members.search(new Search("", null), null, new PageQuery(2, 20));

        assertThat(first.items()).hasSize(20);
        assertThat(first.totalCount()).isEqualTo(23);
        assertThat(first.hasNext()).isTrue();
        assertThat(second.items()).hasSize(3);
        assertThat(second.hasNext()).isFalse();
        List<String> pages = new ArrayList<>(ids(first));
        pages.addAll(ids(second));
        assertThat(pages).isEqualTo(all);
        assertThat(beyond).isEqualTo(new PageResponse<AdminMember>(List.of(), 2, 20, 23, false));

        List<String> bySeven = new ArrayList<>();
        for (int page = 0; page < 4; page++) {
            bySeven.addAll(ids(members.search(new Search("", null), null, new PageQuery(page, 7))));
        }
        assertThat(bySeven).isEqualTo(all);
    }

    @Test
    void 결과가_없으면_빈_목록이고_건수는_0이다() {
        insertFixture();

        assertThat(members.search(new Search("없는사람", null), null, FIRST_PAGE))
                .isEqualTo(new PageResponse<AdminMember>(List.of(), 0, 20, 0, false));
    }

    @Test
    void ID로_모든_필드를_읽고_없으면_비어_있다() {
        jdbc.update("""
                INSERT INTO members (id, provider, provider_user_id, email, name, terms_agreed_at, withdrawn_at,
                                     created_at, updated_at)
                VALUES ('Zx8Yw7Vu6Ts5', 'GOOGLE', NULL, NULL, '탈퇴한 사용자', '2026-12-01T09:30:00.654321Z',
                        '2026-12-03T02:00:00.000001Z', '2026-12-01T09:30:00.123456Z', '2026-12-03T02:00:00.000001Z')
                """);

        assertThat(members.findById("Zx8Yw7Vu6Ts5")).contains(new AdminMember("Zx8Yw7Vu6Ts5", SocialProvider.GOOGLE,
                "탈퇴한 사용자", null, Instant.parse("2026-12-01T09:30:00.123456Z"),
                Instant.parse("2026-12-01T09:30:00.654321Z"), Instant.parse("2026-12-03T02:00:00.000001Z")));
        assertThat(members.findById("Zx8Yw7Vu6Ts6")).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"유나\u202E", "\u0007유나", " "})
    void 이름_규칙에_맞지_않는_옛_이름도_저장된_그대로_돌려준다(String name) {
        insert("memberOld001", SocialProvider.KAKAO, name, "old@kakao.com", T0, null);

        assertThat(search("").items()).extracting(AdminMember::name).containsExactly(name);
        assertThat(members.findById("memberOld001")).map(AdminMember::name).contains(name);
    }

    private PageResponse<AdminMember> search(String q) {
        return members.search(new Search(q, null), null, FIRST_PAGE);
    }

    private static List<String> ids(PageResponse<AdminMember> page) {
        return page.items().stream().map(AdminMember::id).toList();
    }

    private void insertFixture() {
        insert("member000001", SocialProvider.KAKAO, "김유나", "yuna@kakao.com", T0.plusSeconds(60), null);
        insert("member000002", SocialProvider.NAVER, "이민호", "minho@naver.com", T0.plusSeconds(120), null);
        insert("member000003", SocialProvider.GOOGLE, "탈퇴한 사용자", null, T0.plusSeconds(180),
                T0.plus(Duration.ofDays(1)));
        insert("member000004", SocialProvider.KAKAO, "최유나", "choi@kakao.com", T0.plusSeconds(240), null);
    }

    private void insert(String id, SocialProvider provider, String name, String email, Instant joinedAt,
            Instant withdrawnAt) {
        jdbc.update("""
                INSERT INTO members (id, provider, provider_user_id, email, name, terms_agreed_at, withdrawn_at,
                                     created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, id, provider.name(), withdrawnAt == null ? id : null, email, name, utc(joinedAt),
                utc(withdrawnAt), utc(joinedAt), utc(joinedAt));
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant == null ? null : instant.atOffset(ZoneOffset.UTC);
    }
}
