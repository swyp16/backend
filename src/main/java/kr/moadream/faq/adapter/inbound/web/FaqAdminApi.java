package kr.moadream.faq.adapter.inbound.web;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Hidden
@RequestMapping(path = "/v1/admin/faqs", produces = MediaType.APPLICATION_JSON_VALUE)
interface FaqAdminApi {

    @GetMapping
    List<FaqAdminResponse> listAdminFaqs();

    @GetMapping("/{id}")
    FaqAdminResponse getFaq(@PathVariable String id);

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    FaqAdminResponse registerFaq(@Valid @RequestBody FaqAdminContentRequest request);

    @PatchMapping("/{id}")
    FaqAdminResponse updateFaq(@PathVariable String id, @Valid @RequestBody FaqAdminContentRequest request);

    @PatchMapping("/{id}/visibility")
    FaqAdminResponse changeVisibility(@PathVariable String id, @Valid @RequestBody FaqAdminVisibilityRequest request);
}
