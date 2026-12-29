import axios from "axios";
import { handleHttpError } from "@editor/services/httpErrorHandler";
import { setupApiInterceptors } from "@editor/services/apiClientSetup";
import { getApiBaseUrl } from "@editor/services/apiClientConfig";
import { installInMemoryUploads } from "@editor/utils/inMemoryUpload";

// Create axios instance with default config
const apiClient = axios.create({
  baseURL: getApiBaseUrl(),
  responseType: "json",
  withCredentials: true,
});

// Setup interceptors (core does nothing, proprietary adds JWT auth)
setupApiInterceptors(apiClient);
installInMemoryUploads(apiClient);

// ---------- Install error interceptor ----------
apiClient.interceptors.response.use(
  (response) => response,
  async (error) => {
    // 服务端试用拦截（402）或授权服务不可达（503）时通知 LicenseProvider 弹窗并刷新次数
    const code = error?.response?.data?.code;
    if (code === "TRIAL_EXHAUSTED" || code === "LICENSE_OFFLINE") {
      window.dispatchEvent(new CustomEvent("license:blocked", { detail: { code } }));
    }
    await handleHttpError(error); // Handle error (shows toast unless suppressed)
    return Promise.reject(error);
  },
);

// ---------- Exports ----------
export default apiClient;
