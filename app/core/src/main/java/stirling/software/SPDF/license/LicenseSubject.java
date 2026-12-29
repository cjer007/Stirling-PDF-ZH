package stirling.software.SPDF.license;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 计次主体与真实来源 IP 的解析，供 LicenseController 和 LicenseGuardInterceptor 共用。
 *
 * <p>在线实例由 443 反代把 CF-Connecting-IP 写进 X-Forwarded-For，所以优先取它；桌面版直接用硬件码， 不依赖请求头。
 */
public final class LicenseSubject {

    private LicenseSubject() {}

    public static String clientIp(HttpServletRequest req) {
        String h = req.getHeader("X-Forwarded-For");
        if (h != null && !h.isBlank()) {
            String first = h.split(",")[0].trim();
            if (!first.isEmpty()) {
                return first;
            }
        }
        h = req.getHeader("X-Real-IP");
        if (h != null && !h.isBlank()) {
            return h.trim();
        }
        return req.getRemoteAddr();
    }

    /**
     * 计次主体的原始标识。
     *
     * <p>在线模式下用浏览器持久化的设备 ID（移动网络出口 IP 会漂移，按 IP 会把同一人算成多个新用户）； 设备 ID 缺失时回落到 IP。
     */
    public static String subjectSeed(HttpServletRequest req) {
        String dev = req.getHeader("X-Device-Id");
        if (dev != null) {
            dev = dev.trim();
            if (dev.length() >= 16 && dev.length() <= 128) {
                return "device:" + dev;
            }
        }
        return "ip:" + clientIp(req);
    }

    public static String subject(LicenseService service, HttpServletRequest req) {
        return service.subjectFor(service.isOnlineMode() ? subjectSeed(req) : null);
    }
}
