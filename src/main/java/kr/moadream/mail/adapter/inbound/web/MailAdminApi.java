package kr.moadream.mail.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@Hidden
@RequestMapping("/v1/admin/mails")
interface MailAdminApi {

    /** 테스트 메일 한 통을 그 자리에서 보내고 결과를 준다. 항상 200이고 result 로 나눈다. */
    @PostMapping(path = "/test", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    TestMailResponse sendTest(@Valid @RequestBody TestMailRequest request);
}
