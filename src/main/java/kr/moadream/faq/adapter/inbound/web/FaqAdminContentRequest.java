package kr.moadream.faq.adapter.inbound.web;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import kr.moadream.faq.domain.Faq;
import tools.jackson.databind.node.ObjectNode;

record FaqAdminContentRequest(
        @NotBlank @Size(max = Faq.QUESTION_MAX_LENGTH) String question,
        @NotBlank @Size(max = Faq.ANSWER_MAX_LENGTH) String answer) {

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    static FaqAdminContentRequest fromJson(ObjectNode body) {
        return new FaqAdminContentRequest(body.path("question").stringValue(), body.path("answer").stringValue());
    }
}
