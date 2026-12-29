import type { AxiosInstance } from "axios";
import { getDeviceId } from "@editor/license/licenseApi";
import { getBrowserId } from "@editor/utils/browserIdentifier";

export function setupApiInterceptors(client: AxiosInstance): void {
  // Add browser ID header for WAU tracking
  client.interceptors.request.use(
    (config) => {
      const browserId = getBrowserId();
      config.headers["X-Browser-Id"] = browserId;
      // 在线实例按设备 ID 计次，工具请求本身也要带上，服务端才认得出同一台设备
      const deviceId = getDeviceId();
      if (deviceId) {
        config.headers["X-Device-Id"] = deviceId;
      }
      return config;
    },
    (error) => Promise.reject(error),
  );
}

/** Auth headers for raw fetch() calls — empty in core; proprietary/SaaS override. */
export async function getAuthHeaders(): Promise<Record<string, string>> {
  return {};
}
