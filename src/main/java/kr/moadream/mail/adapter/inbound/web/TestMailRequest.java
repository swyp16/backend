package kr.moadream.mail.adapter.inbound.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

record TestMailRequest(@NotBlank @Email @Size(max = 320) String to) {

    /** 메일 주소는 로그에 남기지 않는다. */
    @Override
    public String toString() {
        return "TestMailRequest[to=***]";
    }
}
