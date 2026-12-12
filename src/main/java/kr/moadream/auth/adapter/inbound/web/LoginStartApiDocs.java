package kr.moadream.auth.adapter.inbound.web;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.PathParameter;
import io.swagger.v3.oas.models.parameters.QueryParameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import java.util.stream.StreamSupport;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;

/** 로그인 시작 경로는 컨트롤러가 없어 springdoc 이 찾지 못한다. 그래서 API 문서에 직접 넣는다. */
@Configuration(proxyBeanMethods = false)
class LoginStartApiDocs {

    private static final String DESCRIPTION = """
            소셜 로그인을 시작한다. fetch 로 부르지 않고 화면을 이동시켜 연다(링크, `location.href`).
            응답은 제공자 로그인 화면으로 보내는 302다.

            로그인이 끝나면 프론트 화면으로 돌아온다.
            - 가입한 회원: `{프론트}{returnTo}`
            - 처음 로그인한 회원: `{프론트}/signup`. 가입 화면에서 `GET·POST /v1/auth/signup` 으로 가입을 마친다.
            - 실패하거나 취소: `{프론트}/login?error={provider}&returnTo={returnTo}`(returnTo 는 URL 인코딩)""";

    private static final String RETURN_TO_DESCRIPTION = "로그인 뒤 돌아갈 프론트 화면 경로(예: `/f/ABC123`)."
            + " `/` 로 시작하는 " + LoginSession.RETURN_TO_MAX_LENGTH + "자 이하 경로만 받는다."
            + " `//` 로 시작하거나 `\\`, 공백, 제어 문자, ASCII 밖 글자가 있으면 받지 않는다. 없거나 받지 않으면 홈(`/`)이다."
            + " 쿼리 값은 `encodeURIComponent(경로)`로 넣는다. 한글처럼 ASCII 밖 글자가 있는 경로는"
            + " 퍼센트 인코딩한 경로(예: `/f/%ED%95%9C`)를 다시 `encodeURIComponent`로 넣는다.";

    @Bean
    @Profile("!mock")
    OpenApiCustomizer loginStartApi(InMemoryClientRegistrationRepository clients) {
        List<String> providers = StreamSupport.stream(clients.spliterator(), false)
                .map(ClientRegistration::getRegistrationId)
                .sorted()
                .toList();
        return openApi -> openApi.path(SecurityConfig.AUTHORIZATION_BASE_URI + "/{provider}", new PathItem().get(
                new Operation()
                        .addTagsItem("로그인·가입")
                        .summary("로그인 시작")
                        .description(DESCRIPTION)
                        .addParametersItem(new PathParameter().name("provider").description("소셜 로그인 제공자")
                                .schema(new StringSchema()._enum(providers)))
                        .addParametersItem(new QueryParameter().name("returnTo").required(false)
                                .description(RETURN_TO_DESCRIPTION).schema(new StringSchema()))
                        .responses(new ApiResponses()
                                .addApiResponse("302", new ApiResponse().description("제공자 로그인 화면으로 보낸다"))
                                .addApiResponse("404", new ApiResponse()
                                        .description("등록되지 않은 제공자다(code NOT_FOUND)")))));
    }
}
