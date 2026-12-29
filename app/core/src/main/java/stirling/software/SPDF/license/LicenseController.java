package stirling.software.SPDF.license;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Hidden;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;

/**
 * 授权与试用接口。
 *
 * <p>{@code /status} 拿剩余次数；扣减由 {@link LicenseGuardInterceptor} 在 PDF 工具请求进入时强制完成， 这里的 {@code
 * /consume} 保留给前台预检。所有接口都返回 200 + 扁平 JSON，业务状态放在 {@code ok} 字段里——前端不需要区分 HTTP 错误码。
 */
@Hidden
@RestController
@RequestMapping("/api/v1/license")
@RequiredArgsConstructor
public class LicenseController {

    private final LicenseService licenseService;

    @GetMapping(value = "/status", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> status(HttpServletRequest req) {
        Map<String, Object> r =
                new LinkedHashMap<>(
                        licenseService.checkin(
                                LicenseSubject.subject(licenseService, req),
                                LicenseSubject.clientIp(req)));
        r.putIfAbsent("ok", true);
        return r;
    }

    @PostMapping(value = "/consume", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> consume(
            HttpServletRequest req, @RequestBody(required = false) Map<String, Object> body) {
        String feature = body == null ? "" : String.valueOf(body.getOrDefault("feature", ""));
        Map<String, Object> r =
                new LinkedHashMap<>(
                        licenseService.consume(
                                LicenseSubject.subject(licenseService, req),
                                feature,
                                LicenseSubject.clientIp(req)));
        r.putIfAbsent("ok", true);
        return r;
    }

    @PostMapping(value = "/redeem", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> redeem(
            HttpServletRequest req, @RequestBody(required = false) Map<String, Object> body) {
        String code = body == null ? "" : String.valueOf(body.getOrDefault("code", ""));
        Map<String, Object> r =
                new LinkedHashMap<>(
                        licenseService.redeem(
                                LicenseSubject.subject(licenseService, req),
                                code,
                                LicenseSubject.clientIp(req)));
        r.putIfAbsent("ok", false);
        return r;
    }

    @PostMapping(value = "/apply", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> apply(
            HttpServletRequest req, @RequestBody(required = false) Map<String, Object> body) {
        String email = body == null ? "" : String.valueOf(body.getOrDefault("email", ""));
        Map<String, Object> r =
                new LinkedHashMap<>(
                        licenseService.apply(
                                LicenseSubject.subject(licenseService, req),
                                email,
                                LicenseSubject.clientIp(req)));
        r.putIfAbsent("ok", false);
        return r;
    }

    @GetMapping(value = "/machine", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> machine(HttpServletRequest req) {
        return Map.of(
                "machine_code", LicenseSubject.subject(licenseService, req),
                "online_mode", licenseService.isOnlineMode());
    }
}
