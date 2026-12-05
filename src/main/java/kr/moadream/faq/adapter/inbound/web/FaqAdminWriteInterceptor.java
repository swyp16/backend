package kr.moadream.faq.adapter.inbound.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.accept.HeaderContentNegotiationStrategy;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

class FaqAdminWriteInterceptor implements HandlerInterceptor {

    private final HeaderContentNegotiationStrategy negotiation = new HeaderContentNegotiationStrategy();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws HttpMediaTypeNotAcceptableException {
        if (handler instanceof HandlerMethod method && FaqAdminApi.class.isAssignableFrom(method.getBeanType())
                && (HttpMethod.POST.matches(request.getMethod()) || HttpMethod.PATCH.matches(request.getMethod()))) {
            var ranges = negotiation.resolveMediaTypes(new ServletWebRequest(request));
            MediaType best = null;
            for (MediaType range : ranges) {
                // 성공 응답은 미디어 매개변수가 없는 application/json이다.
                if (range.includes(MediaType.APPLICATION_JSON) && range.removeQualityValue().getParameters().isEmpty()
                        && (best == null || preferred(range, best))) {
                    best = range;
                }
            }
            if (best == null || best.getQualityValue() == 0) {
                throw new HttpMediaTypeNotAcceptableException(List.of(MediaType.APPLICATION_JSON));
            }
        }
        return true;
    }

    private static boolean preferred(MediaType candidate, MediaType current) {
        // Spring의 MediaType 비교는 q 값을 우선하므로 미디어 범위만 비교한다.
        MediaType candidateRange = candidate.removeQualityValue();
        MediaType currentRange = current.removeQualityValue();
        return candidateRange.isMoreSpecific(currentRange)
                || (!currentRange.isMoreSpecific(candidateRange) && candidate.getQualityValue() > current.getQualityValue());
    }
}
