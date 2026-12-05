package kr.moadream.faq.adapter.inbound.web;

import com.fasterxml.jackson.annotation.JsonCreator;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.node.ObjectNode;

record FaqAdminVisibilityRequest(@NotNull Boolean visible) {

    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    static FaqAdminVisibilityRequest fromJson(ObjectNode body) {
        var visible = body.path("visible");
        return new FaqAdminVisibilityRequest(visible.isBoolean() ? visible.booleanValue() : null);
    }
}
