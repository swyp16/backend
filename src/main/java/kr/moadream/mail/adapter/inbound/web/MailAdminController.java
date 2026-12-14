package kr.moadream.mail.adapter.inbound.web;

import kr.moadream.mail.application.port.inbound.SendTestMailUseCase;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!mock")
class MailAdminController implements MailAdminApi {

    private final SendTestMailUseCase testMail;

    MailAdminController(SendTestMailUseCase testMail) {
        this.testMail = testMail;
    }

    @Override
    public TestMailResponse sendTest(TestMailRequest request) {
        return TestMailResponse.from(testMail.sendTest(request.to()));
    }
}
