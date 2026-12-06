package kr.moadream.auth.adapter.inbound.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Optional;
import kr.moadream.auth.application.port.inbound.SocialProfile;

final class LoginSession {

    static final String DEFAULT_RETURN_TO = "/";
    private static final String RETURN_TO = "returnTo";
    private static final String PENDING_SIGNUP = "pendingSignup";
    private static final int RETURN_TO_MAX_LENGTH = 500;

    private LoginSession() {
    }

    static void saveReturnTo(HttpServletRequest request, String returnTo) {
        request.getSession().setAttribute(RETURN_TO, isOwnPath(returnTo) ? returnTo : DEFAULT_RETURN_TO);
    }

    static String returnTo(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(RETURN_TO) instanceof String path ? path : DEFAULT_RETURN_TO;
    }

    static void startSignup(HttpServletRequest request, SocialProfile pending) {
        HttpSession session = request.getSession();
        request.changeSessionId();
        session.setAttribute(PENDING_SIGNUP, pending);
    }

    static Optional<SocialProfile> pendingSignup(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(PENDING_SIGNUP) instanceof SocialProfile pending
                ? Optional.of(pending)
                : Optional.empty();
    }

    static void end(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    static boolean isOwnPath(String path) {
        return path != null
                && path.length() <= RETURN_TO_MAX_LENGTH
                && path.startsWith("/")
                && !path.startsWith("//")
                && path.indexOf('\\') < 0
                && path.chars().allMatch(c -> c > 0x20 && c < 0x7f);
    }
}
