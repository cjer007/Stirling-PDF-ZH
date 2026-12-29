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
     * <p>在线模式优先用浏览器指纹（清 localStorage 不会换身份，同一浏览器仍算同一台设备）； 指纹缺失或格式不对
     * 时回落到设备 ID，再回落到 IP。
     */
    public static String subjectSeed(HttpServletRequest req) {
        String fp = req.getHeader("X-Device-Fp");
        if (fp != null) {
            fp = fp.trim().toLowerCase();
            if (fp.matches("[0-9a-f]{16,64}")) {
                return "fp:" + fp;
            }
        }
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
