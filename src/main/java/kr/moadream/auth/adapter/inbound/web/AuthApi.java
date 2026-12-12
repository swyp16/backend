package kr.moadream.auth.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(name = "로그인·가입")
@RequestMapping("/v1/auth")
public interface AuthApi {

    @Operation(summary = "가입 화면 기본값", description = "02-S 이름 칸의 기본값과 이메일")
    @GetMapping("/signup")
    SignupResponse getSignup(HttpServletRequest request);

    @Operation(summary = "가입", description = "약관 동의(02-A)와 이름(02-S)을 받아 회원을 만든다. returnTo 는 가입 뒤 보낼 화면 경로다."
            + " 이름에 제어문자·줄 구분 문자·짝 없는 서로게이트·글자 방향 제어문자가 있거나 보이는 글자가 없으면 400이다."
            + " 동의받을 약관이 등록되지 않았으면 503 TERMS_NOT_READY이고 회원을 만들지 않는다.")
    @PostMapping("/signup")
    SignupCompleteResponse signup(@Valid @RequestBody SignupRequest body, HttpServletRequest request,
            HttpServletResponse response);

    @Operation(summary = "연장")
    @PostMapping("/refresh")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void refresh(@Parameter(hidden = true) @CookieValue(name = AuthCookies.REFRESH, required = false) String refreshToken,
            HttpServletResponse response);

    @Operation(summary = "로그아웃")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Parameter(hidden = true) @CookieValue(name = AuthCookies.REFRESH, required = false) String refreshToken,
            HttpServletResponse response);
}
