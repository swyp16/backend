package kr.moadream.faq.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Operation;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/v1/support")
interface FaqApi {

    @Operation(summary = "FAQ 목록 조회", description = "로그인 없이 고객지원 FAQ를 화면 표시 순서대로 조회합니다.")
    @GetMapping("/faqs")
    List<FaqResponse> listFaqs();
}
