package kr.moadream.mail.adapter.inbound.web;

import kr.moadream.mail.application.port.inbound.SendTestMailUseCase.Outcome;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

/** mock 서버는 메일을 보내지 않는다. 주소와 관계없이 SKIPPED 다. */
@RestController
@Profile("mock")
class MailAdminMockController implements MailAdminApi {

    @Override
    public TestMailResponse sendTest(TestMailRequest request) {
        return new TestMailResponse(Outcome.SKIPPED, null, null);
    }
}
