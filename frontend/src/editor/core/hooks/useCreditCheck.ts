/**
 * 工具执行前的试用状态预检。
 *
 * 真正的扣减在服务端（LicenseGuardInterceptor）——请求进入 PDF 工具控制器前统一扣一次，
 * 直接调 API 也绕不过。这里只查状态：次数用完就提前弹窗，不必等请求打回来。
 *
 * 连不上授权服务时不在这里拦：已付费用户有本地缓存可离线放行，由服务端判定。
 */
import { fetchStatus } from "@editor/license/licenseApi";

export function useCreditCheck(operationType?: string, _endpoint?: string) {
  return {
    checkCredits: async (_runtimeEndpoint?: string): Promise<string | null> => {
      const s = await fetchStatus();
      if (!s || s.paid || s.degraded) {
        return null;
      }
      if ((s.trial_left ?? 0) <= 0) {
        return "免费试用已结束，激活终身版后可继续使用";
      }
      return null;
    },
  };
}
