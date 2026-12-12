package kr.moadream.support.adapter.inbound.web;

import jakarta.validation.constraints.NotBlank;

record InquiryAnswerRequest(@NotBlank String answer) {
}
