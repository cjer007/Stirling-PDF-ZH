/**
 * 在线试用的浏览器指纹。
 *
 * 只靠 localStorage 的随机设备 ID，清一次站点数据就能换 5 次额度。指纹从浏览器与设备本身
 * 派生，清存储后重算出同一个值，同一浏览器仍算同一台设备。
 *
 * 只取相对稳定的项：画布渲染、WebGL、屏幕、时区、语言、硬件并发。UA 里的版本号会随浏览器
 * 更新变化，先剥掉数字再参与哈希。
 *
 * 指纹不是硬件码：换浏览器或改指纹特征仍可能得到新额度，这属于浏览器形态的固有限制；
 * 配合同 IP 设备数上限与次数限制使用。
 */
const FP_KEY = "stirling_zh_device_fp";

let cached = "";
let pending: Promise<string> | null = null;

function safeLocalGet(): string {
  try {
    return localStorage.getItem(FP_KEY) || "";
  } catch {
    return "";
  }
}

function safeLocalSet(v: string) {
  try {
    localStorage.setItem(FP_KEY, v);
  } catch {
    // 无痕模式禁用存储：本次会话仍用内存值
  }
}

export function getFingerprintSync(): string {
  if (cached) return cached;
  cached = safeLocalGet();
  return cached;
}

export function initFingerprint(): Promise<string> {
  const existing = getFingerprintSync();
  if (existing) return Promise.resolve(existing);
  if (!pending) {
    pending = compute()
      .then((v) => {
        cached = v;
        if (v) safeLocalSet(v);
        return v;
      })
      .catch(() => "");
  }
  return pending;
}

async function compute(): Promise<string> {
  const parts: string[] = [];
  try {
    const nav = navigator as Navigator & { deviceMemory?: number };
    parts.push(nav.userAgent.replace(/\d+(\.\d+)*/g, ""));
    parts.push(nav.platform || "");
    parts.push((nav.languages || []).join(","));
    parts.push(String(nav.hardwareConcurrency || 0));
    parts.push(String(nav.deviceMemory || 0));
    parts.push(`${screen.width}x${screen.height}x${screen.colorDepth}`);
    parts.push(Intl.DateTimeFormat().resolvedOptions().timeZone || "");
    parts.push(canvasSignature());
    parts.push(webglSignature());
  } catch {
    // 个别属性读不到就跳过，剩下的仍能用
  }
  return sha256Hex(parts.join("|"));
}

function canvasSignature(): string {
  try {
    const c = document.createElement("canvas");
    c.width = 240;
    c.height = 60;
    const ctx = c.getContext("2d");
    if (!ctx) return "";
    ctx.fillStyle = "#f60";
    ctx.fillRect(10, 10, 100, 30);
    ctx.textBaseline = "top";
    ctx.font = "14px 'Arial'";
    ctx.fillStyle = "#069";
    ctx.fillText("StirlingPDF-fingerprint-指纹", 2, 15);
    ctx.strokeStyle = "#0f6";
    ctx.strokeText("fp-2026", 140, 20);
    return c.toDataURL();
  } catch {
    return "";
  }
}

function webglSignature(): string {
  try {
    const c = document.createElement("canvas");
    const gl = (c.getContext("webgl") || c.getContext("experimental-webgl")) as
      | WebGLRenderingContext
      | null;
    if (!gl) return "";
    const ext = gl.getExtension("WEBGL_debug_renderer_info");
    const vendor = ext ? gl.getParameter(ext.UNMASKED_VENDOR_WEBGL) : gl.getParameter(gl.VENDOR);
    const renderer = ext
      ? gl.getParameter(ext.UNMASKED_RENDERER_WEBGL)
      : gl.getParameter(gl.RENDERER);
    return String(vendor) + "|" + String(renderer);
  } catch {
    return "";
  }
}

async function sha256Hex(input: string): Promise<string> {
  const bytes = new TextEncoder().encode(input);
  try {
    const digest = await crypto.subtle.digest("SHA-256", bytes);
    return Array.from(new Uint8Array(digest))
      .map((b) => b.toString(16).padStart(2, "0"))
      .join("")
      .slice(0, 32);
  } catch {
    // 非安全上下文（http）没有 subtle，退回简单 32 位哈希
    let h = 0x811c9dc5;
    for (let i = 0; i < bytes.length; i++) {
      h ^= bytes[i];
      h = Math.imul(h, 0x01000193) >>> 0;
    }
    return h.toString(16).padStart(8, "0").repeat(4).slice(0, 32);
  }
}
