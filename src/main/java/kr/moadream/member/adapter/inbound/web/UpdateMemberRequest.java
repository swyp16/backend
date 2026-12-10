package kr.moadream.member.adapter.inbound.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import kr.moadream.member.domain.MemberName;

record UpdateMemberRequest(@NotBlank @Size(max = MemberName.MAX_LENGTH) String name) {
}
