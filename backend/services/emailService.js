const nodemailer = require('nodemailer');

const DEFAULT_SMTP_HOST = 'smtp.gmail.com';
const DEFAULT_SMTP_PORT = 587;
const DEFAULT_FROM_NAME = 'Urii Handmade';
const WEBHOOK_TIMEOUT_MS = 15000;
const GMAIL_API_TIMEOUT_MS = 10000;
const SMTP_CONNECTION_TIMEOUT_MS = 8000;
const SMTP_GREETING_TIMEOUT_MS = 8000;
const SMTP_SOCKET_TIMEOUT_MS = 10000;
const TOKEN_EXPIRY_BUFFER_MS = 60 * 1000;

let cachedTransporter = null;
let cachedTransportKey = null;
let cachedCreateTransportRef = null;

let cachedGmailAccessToken = null;
let cachedGmailTokenExpiry = 0;
let cachedGmailTokenKey = null;

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function sanitizeHeaderText(value, fallback) {
  const cleaned = String(value ?? '')
    .replace(/[\r\n"]+/g, ' ')
    .trim();
  return cleaned || fallback;
}

function encodeMimeHeader(value) {
  if (/^[\x20-\x7E]*$/.test(value)) return value;
  return `=?UTF-8?B?${Buffer.from(value, 'utf8').toString('base64')}?=`;
}

function toBase64Url(input) {
  return Buffer.from(input, 'utf8')
    .toString('base64')
    .replace(/\+/g, '-')
    .replace(/\//g, '_')
    .replace(/=+$/, '');
}

function createEmailError(code, message, httpStatus = 502) {
  const err = new Error(message);
  err.code = code;
  err.httpStatus = httpStatus;
  return err;
}

function getMailConfig() {
  const user = (process.env.EMAIL_USER || '').trim();
  const rawPass = process.env.EMAIL_APP_PASSWORD || process.env.EMAIL_PASS || '';
  const pass = rawPass.replace(/\s+/g, '');
  const host = (process.env.SMTP_HOST || DEFAULT_SMTP_HOST).trim();
  const port = Number(process.env.SMTP_PORT) || DEFAULT_SMTP_PORT;
  const secure = port === 465;
  const fromName = sanitizeHeaderText(process.env.EMAIL_FROM_NAME, DEFAULT_FROM_NAME);

  const webhookUrl = (process.env.EMAIL_WEBHOOK_URL || '').trim();
  const webhookSecret = (process.env.EMAIL_WEBHOOK_SECRET || '').trim();

  const gmailRefreshToken = (process.env.GMAIL_REFRESH_TOKEN || '').trim();
  const gmailClientId = (process.env.GMAIL_CLIENT_ID || process.env.GOOGLE_OAUTH_CLIENT_ID || '').trim();
  const gmailClientSecret = (process.env.GMAIL_CLIENT_SECRET || process.env.GOOGLE_OAUTH_CLIENT_SECRET || '').trim();

  return {
    user,
    pass,
    host,
    port,
    secure,
    fromName,
    webhookUrl,
    webhookSecret,
    gmailRefreshToken,
    gmailClientId,
    gmailClientSecret
  };
}

function getTransporter(config) {
  const { user, pass, host, port, secure } = config;
  if (!user || !pass) {
    return null;
  }

  const transportKey = `${host}:${port}:${secure}:${user}:${pass.length}`;
  if (
    cachedTransporter &&
    cachedTransportKey === transportKey &&
    cachedCreateTransportRef === nodemailer.createTransport
  ) {
    return cachedTransporter;
  }

  cachedCreateTransportRef = nodemailer.createTransport;
  cachedTransportKey = transportKey;
  cachedTransporter = nodemailer.createTransport({
    host,
    port,
    secure,
    requireTLS: port === 587,
    auth: { user, pass },
    connectionTimeout: SMTP_CONNECTION_TIMEOUT_MS,
    greetingTimeout: SMTP_GREETING_TIMEOUT_MS,
    socketTimeout: SMTP_SOCKET_TIMEOUT_MS
  });

  return cachedTransporter;
}

async function sendViaWebhook(config, { toEmail, subject, htmlContent }) {
  if (!config.webhookUrl) return null;

  const response = await fetch(config.webhookUrl, {
    method: 'POST',
    redirect: 'follow',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      secret: config.webhookSecret || undefined,
      to: toEmail,
      fromName: config.fromName,
      subject,
      htmlBody: htmlContent
    }),
    signal: AbortSignal.timeout(WEBHOOK_TIMEOUT_MS)
  });

  const rawText = await response.text().catch(() => '');
  let data = null;
  try {
    data = rawText ? JSON.parse(rawText) : null;
  } catch {
    data = null;
  }

  if (!response.ok || !data || data.ok !== true) {
    const errReason = data?.error || (response.ok ? 'INVALID_WEBHOOK_RESPONSE' : `HTTP_${response.status}`);
    console.error('[URII OTP EMAIL] Gửi email qua Apps Script Webhook thất bại:', errReason);
    if (errReason === 'UNAUTHORIZED' || response.status === 401 || response.status === 403) {
      throw createEmailError(
        'EMAIL_WEBHOOK_AUTH_FAILED',
        'Xác thực Email Webhook thất bại. Vui lòng kiểm tra EMAIL_WEBHOOK_SECRET và quyền truy cập Web App (Anyone).',
        503
      );
    }
    throw createEmailError(
      'EMAIL_WEBHOOK_FAILED',
      'Không thể gửi email xác thực OTP qua Email Webhook lúc này.',
      502
    );
  }

  console.log('[URII OTP EMAIL] Email đã được gửi thành công qua Apps Script Webhook.');
  return { success: true, provider: 'apps-script' };
}

async function getGmailAccessToken(config, forceRefresh = false) {
  const { gmailClientId, gmailClientSecret, gmailRefreshToken } = config;
  const tokenKey = `${gmailClientId}:${gmailRefreshToken.slice(-8)}`;

  if (
    !forceRefresh &&
    cachedGmailAccessToken &&
    cachedGmailTokenKey === tokenKey &&
    Date.now() < cachedGmailTokenExpiry - TOKEN_EXPIRY_BUFFER_MS
  ) {
    return cachedGmailAccessToken;
  }

  const body = new URLSearchParams({
    client_id: gmailClientId,
    client_secret: gmailClientSecret,
    refresh_token: gmailRefreshToken,
    grant_type: 'refresh_token'
  });

  const response = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body: body.toString(),
    signal: AbortSignal.timeout(GMAIL_API_TIMEOUT_MS)
  });

  const payload = await response.json().catch(() => ({}));
  if (!response.ok || !payload.access_token) {
    console.error('[URII OTP EMAIL] Không lấy được access token Gmail API:', response.status, payload.error || 'UNKNOWN');
    cachedGmailAccessToken = null;
    cachedGmailTokenExpiry = 0;
    throw createEmailError(
      'GMAIL_API_AUTH_FAILED',
      'Xác thực Gmail API thất bại. Vui lòng kiểm tra GMAIL_REFRESH_TOKEN và OAuth Client ID/Secret.',
      503
    );
  }

  const expiresInMs = (Number(payload.expires_in) || 3600) * 1000;
  cachedGmailAccessToken = payload.access_token;
  cachedGmailTokenKey = tokenKey;
  cachedGmailTokenExpiry = Date.now() + expiresInMs;
  return cachedGmailAccessToken;
}

function buildRawMimeMessage({ fromName, fromEmail, toEmail, subject, htmlContent }) {
  const encodedFromName = encodeMimeHeader(fromName);
  const fromHeader = fromEmail ? `"${encodedFromName}" <${fromEmail}>` : `"${encodedFromName}"`;
  const lines = [
    `From: ${fromHeader}`,
    `To: ${toEmail}`,
    `Subject: ${encodeMimeHeader(subject)}`,
    'MIME-Version: 1.0',
    'Content-Type: text/html; charset=UTF-8',
    'Content-Transfer-Encoding: base64',
    '',
    Buffer.from(htmlContent, 'utf8').toString('base64')
  ];
  return toBase64Url(lines.join('\r\n'));
}

async function sendViaGmailApi(config, { toEmail, subject, htmlContent }) {
  if (!config.gmailRefreshToken) return null;

  if (!config.gmailClientId || !config.gmailClientSecret) {
    throw createEmailError(
      'EMAIL_NOT_CONFIGURED',
      'Thiếu GOOGLE_OAUTH_CLIENT_ID / GOOGLE_OAUTH_CLIENT_SECRET (hoặc GMAIL_CLIENT_ID / GMAIL_CLIENT_SECRET) để gửi qua Gmail API.',
      503
    );
  }

  const raw = buildRawMimeMessage({
    fromName: config.fromName,
    fromEmail: config.user,
    toEmail,
    subject,
    htmlContent
  });

  const postMessage = async (accessToken) => fetch('https://gmail.googleapis.com/gmail/v1/users/me/messages/send', {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${accessToken}`,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({ raw }),
    signal: AbortSignal.timeout(GMAIL_API_TIMEOUT_MS)
  });

  let accessToken = await getGmailAccessToken(config, false);
  let response = await postMessage(accessToken);

  if (response.status === 401) {
    accessToken = await getGmailAccessToken(config, true);
    response = await postMessage(accessToken);
  }

  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    const errStatus = data?.error?.status || response.status;
    const errMessage = data?.error?.message || 'GMAIL_API_ERROR';
    console.error('[URII OTP EMAIL] Gửi email Gmail API thất bại:', errStatus, errMessage);
    throw createEmailError(
      'GMAIL_API_SEND_FAILED',
      'Không thể gửi email xác thực OTP qua Gmail API lúc này.',
      502
    );
  }

  console.log('[URII OTP EMAIL] Email đã được gửi thành công qua Gmail API. MessageId:', data.id || 'ok');
  return { success: true, provider: 'gmail-api', messageId: data.id };
}

/**
 * Gửi email chứa mã OTP xác thực:
 * 1. Ưu tiên Google Apps Script Web App (EMAIL_WEBHOOK_URL — HTTPS 443, gửi thẳng từ Gmail, không hết hạn 7 ngày).
 * 2. Kế đến Gmail REST API (GMAIL_REFRESH_TOKEN — HTTPS 443).
 * 3. Fallback Gmail SMTP (Nodemailer smtp.gmail.com:587, secure=false, STARTTLS) với transporter dùng chung.
 * @param {string} toEmail Email người nhận
 * @param {string} name Tên người nhận
 * @param {string} otp Mã OTP 6 chữ số
 * @param {'register' | 'reset-password'} purpose Mục đích xác thực
 */
async function sendOtpEmail(toEmail, name, otp, purpose = 'register', options = {}) {
  const config = getMailConfig();
  const isReset = purpose === 'reset-password';
  const subtitle = isReset ? 'Yêu cầu đặt lại mật khẩu' : 'Xác thực tài khoản của bạn';
  const messageBody = isReset
    ? 'Bạn đã yêu cầu đặt lại mật khẩu cho tài khoản tại <strong>Urii</strong>. Dưới đây là mã xác thực OTP của bạn để hoàn tất việc đổi mật khẩu mới:'
    : 'Cảm ơn bạn đã đăng ký tài khoản tại <strong>Urii</strong>. Dưới đây là mã xác thực OTP của bạn để hoàn tất việc đăng ký:';
  const subject = isReset
    ? `[Urii] Mã OTP đặt lại mật khẩu: ${otp}`
    : `[Urii] Mã xác thực OTP đăng ký tài khoản: ${otp}`;
  const safeName = escapeHtml(name || 'bạn');

  const htmlContent = `
    <div style="font-family: Arial, 'Helvetica Neue', Helvetica, sans-serif; max-width: 520px; margin: 0 auto; padding: 24px; background: #ffffff; border: 1px solid #e8e8e8; border-radius: 12px; box-shadow: 0 4px 15px rgba(0,0,0,0.05);">
      <div style="text-align: center; margin-bottom: 24px;">
        <h1 style="color: #840001; margin: 0; font-size: 26px; font-weight: 800; letter-spacing: 1px;">URII</h1>
        <p style="color: #666; font-size: 14px; margin: 4px 0 0;">${subtitle}</p>
      </div>
      
      <p style="font-size: 15px; color: #333; line-height: 1.6;">
        Xin chào <strong>${safeName}</strong>,
      </p>
      <p style="font-size: 15px; color: #555; line-height: 1.6;">
        ${messageBody}
      </p>

      <div style="background-color: #fdf2f2; border: 2px dashed #840001; border-radius: 8px; padding: 18px; text-align: center; margin: 24px 0;">
        <span style="font-size: 36px; font-weight: bold; color: #840001; letter-spacing: 8px; font-family: monospace;">${otp}</span>
      </div>

      <div style="background: #fff8e1; border-left: 4px solid #f59e0b; padding: 12px 16px; border-radius: 4px; margin-bottom: 24px;">
        <p style="margin: 0; color: #b45309; font-size: 13.5px; line-height: 1.5;">
          ⏱️ <strong>Lưu ý quan trọng:</strong> Mã xác thực chỉ có hiệu lực trong vòng <strong>60 giây (1 phút)</strong>. Sau thời gian này mã sẽ tự động hết hiệu lực.
        </p>
      </div>

      <p style="font-size: 13px; color: #777; line-height: 1.5;">
        Nếu bạn không thực hiện yêu cầu này, vui lòng bỏ qua email. Tuyệt đối không chia sẻ mã này cho bất kỳ ai.
      </p>

      <hr style="border: none; border-top: 1px solid #f0f0f0; margin: 24px 0 16px;" />
      
      <p style="font-size: 12px; color: #999; text-align: center; margin: 0;">
        © ${new Date().getFullYear()} ${escapeHtml(config.fromName)}. Tất cả các quyền được bảo lưu.
      </p>
    </div>
  `;

  if (config.webhookUrl) {
    try {
      const webhookResult = await sendViaWebhook(config, { toEmail, subject, htmlContent });
      if (webhookResult) return webhookResult;
    } catch (error) {
      if (error.code && error.httpStatus) throw error;
      console.error('[URII OTP EMAIL] Lỗi kết nối Email Webhook:', error.name, error.message);
      throw createEmailError(
        'EMAIL_WEBHOOK_FAILED',
        'Không thể kết nối Email Webhook lúc này.',
        502
      );
    }
  }

  if (config.gmailRefreshToken) {
    try {
      const apiResult = await sendViaGmailApi(config, { toEmail, subject, htmlContent });
      if (apiResult) return apiResult;
    } catch (error) {
      if (error.code && error.httpStatus) throw error;
      console.error('[URII OTP EMAIL] Lỗi kết nối Gmail API:', error.name, error.message);
      throw createEmailError(
        'GMAIL_API_SEND_FAILED',
        'Không thể gửi email xác thực OTP qua Gmail API lúc này.',
        502
      );
    }
  }

  const transporter = getTransporter(config);

  if (!transporter) {
    console.warn('[URII OTP EMAIL] Email chưa được cấu hình (thiếu EMAIL_WEBHOOK_URL, GMAIL_REFRESH_TOKEN hoặc EMAIL_USER/EMAIL_APP_PASSWORD).');
    if (options.strict) {
      throw createEmailError(
        'EMAIL_NOT_CONFIGURED',
        'Dịch vụ gửi email OTP chưa được cấu hình trên máy chủ.',
        503
      );
    }
    return { success: true, simulated: true };
  }

  try {
    const info = await transporter.sendMail({
      from: `"${config.fromName}" <${config.user}>`,
      to: toEmail,
      subject,
      html: htmlContent
    });
    console.log('[URII OTP EMAIL] Email đã được gửi thành công qua Gmail SMTP. MessageId:', info.messageId);
    return { success: true, provider: 'smtp', messageId: info.messageId };
  } catch (error) {
    const errCode = error.code || 'SMTP_ERROR';
    console.error('[URII OTP EMAIL] Gửi email SMTP thất bại:', errCode);
    const isNetworkBlockedOrTimeout = ['ETIMEDOUT', 'ECONNECTION', 'ENETUNREACH', 'ECONNREFUSED', 'ESOCKET'].includes(errCode)
      || /timeout/i.test(error.message || '');
    if (isNetworkBlockedOrTimeout) {
      console.error('[URII OTP EMAIL] Gợi ý: Máy chủ không thể kết nối smtp.gmail.com (cổng 587 bị chặn). Hãy cấu hình EMAIL_WEBHOOK_URL hoặc GMAIL_REFRESH_TOKEN.');
      throw createEmailError(
        'SMTP_BLOCKED_OR_TIMEOUT',
        'Máy chủ không kết nối được Gmail SMTP (cổng 587 bị chặn). Vui lòng cấu hình EMAIL_WEBHOOK_URL để gửi qua HTTPS.',
        503
      );
    }
    if (errCode === 'EAUTH') {
      throw createEmailError(
        'SMTP_AUTH_FAILED',
        'Xác thực Gmail SMTP thất bại. Vui lòng kiểm tra EMAIL_USER và EMAIL_APP_PASSWORD.',
        503
      );
    }
    throw createEmailError(
      'EMAIL_SEND_FAILED',
      'Không thể gửi email xác thực OTP lúc này.',
      502
    );
  }
}

module.exports = {
  sendOtpEmail
};
