package kr.moadream.faq.adapter.inbound.web;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.NotBlank;
import tools.jackson.databind.node.ObjectNode;

record FaqAdminContentRequest(@NotBlank String question, @NotBlank String answer) {

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    static FaqAdminContentRequest fromJson(ObjectNode body) {
        return new FaqAdminContentRequest(body.path("question").stringValue(), body.path("answer").stringValue());
    }
}
