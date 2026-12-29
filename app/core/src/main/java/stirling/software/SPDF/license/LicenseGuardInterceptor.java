package stirling.software.SPDF.license;

import java.io.IOException;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 服务端强制扣减试用次数。
 *
 * <p>前端 useCreditCheck 只是操作前的预检，直接调 API 可以绕过。扣减必须在请求进入 Controller 前完成， 只有 {@code
 * stirling.software.SPDF.controller.api} 包下的 PDF 工具控制器会被计次；配置、账户、 授权接口等不在其内。
 *
 * <p>试用用户必须联网校验：授权服务不可达时不放行（否则拔网线即可无限用）。已付费用户用上次成功校验的 付费状态离线放行。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LicenseGuardInterceptor implements HandlerInterceptor {

    private final LicenseService licenseService;

    private static final String[] SKIP_PREFIXES = {
        "/api/v1/license/",
        "/api/v1/settings/",
        "/api/v1/info/",
        "/api/v1/config/",
        "/api/v1/user/",
        "/api/v1/account/",
        "/api/v1/team/",
        "/api/v1/invite/",
        "/api/v1/admin/",
        "/api/v1/database/",
        "/api/v1/proprietary/",
        "/api/v1/ui-data/",
        "/api/v1/auth/"
    };

    @Override
    public boolean preHandle(
            HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        if (!(handler instanceof HandlerMethod hm)) {
            return true;
        }
        String method = request.getMethod();
        if (!"POST".equalsIgnoreCase(method) && !"PUT".equalsIgnoreCase(method)) {
            return true;
        }
        String path = stripContext(request);
        for (String skip : SKIP_PREFIXES) {
            if (path.startsWith(skip)) {
                return true;
            }
        }
        if (!hm.getBeanType()
                .getPackageName()
                .startsWith("stirling.software.SPDF.controller.api")) {
            return true;
        }

        String subject = LicenseSubject.subject(licenseService, request);
        String cip = LicenseSubject.clientIp(request);
        Map<String, Object> r = licenseService.consume(subject, hm.getMethod().getName(), cip);

        boolean ok = Boolean.TRUE.equals(r.get("ok"));
        boolean degraded = Boolean.TRUE.equals(r.get("degraded"));
        if (ok && !degraded) {
            return true;
        }
        if (degraded) {
            if (licenseService.isKnownPaid(subject)) {
                return true;
            }
            deny(response, 503, "LICENSE_OFFLINE", "无法连接授权服务，请检查网络后重试");
            return false;
        }
        Object serverMsg = r.get("msg");
        String message =
                serverMsg == null || String.valueOf(serverMsg).isBlank()
                        ? "免费试用已结束，激活终身版后可继续使用"
                        : String.valueOf(serverMsg);
        deny(response, 402, "TRIAL_EXHAUSTED", message);
        return false;
    }

    private static String stripContext(HttpServletRequest request) {
        String path = request.getRequestURI();
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) {
            return path.substring(ctx.length());
        }
        return path;
    }

    private static void deny(HttpServletResponse response, int status, String code, String message)
            throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter()
                .write("{\"ok\":false,\"code\":\"" + code + "\",\"message\":\"" + message + "\"}");
    }
}
