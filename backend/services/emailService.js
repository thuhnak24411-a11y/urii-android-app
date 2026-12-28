const nodemailer = require('nodemailer');

const HTTP_EMAIL_TIMEOUT_MS = 10000;
const SMTP_CONNECTION_TIMEOUT_MS = 8000;
const SMTP_GREETING_TIMEOUT_MS = 8000;
const SMTP_SOCKET_TIMEOUT_MS = 10000;

function escapeHtml(value) {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function createEmailError(code, message, httpStatus = 502) {
  const err = new Error(message);
  err.code = code;
  err.httpStatus = httpStatus;
  return err;
}

function createTransporter() {
  const user = process.env.EMAIL_USER;
  const pass = process.env.EMAIL_APP_PASSWORD || process.env.EMAIL_PASS;

  if (user && pass) {
    const port = Number(process.env.SMTP_PORT) || 587;
    const timeouts = {
      connectionTimeout: SMTP_CONNECTION_TIMEOUT_MS,
      greetingTimeout: SMTP_GREETING_TIMEOUT_MS,
      socketTimeout: SMTP_SOCKET_TIMEOUT_MS
    };

    if (process.env.SMTP_HOST) {
      return nodemailer.createTransport({
        host: process.env.SMTP_HOST,
        port,
        secure: port === 465,
        auth: { user, pass },
        ...timeouts
      });
    }

    return nodemailer.createTransport({
      service: 'gmail',
      auth: { user, pass },
      ...timeouts
    });
  }

  return null;
}

async function sendViaBrevo({ toEmail, name, subject, htmlContent }) {
  const apiKey = (process.env.BREVO_API_KEY || '').trim();
  const senderEmail = (process.env.BREVO_SENDER_EMAIL || process.env.EMAIL_USER || '').trim();
  const senderName = (process.env.BREVO_SENDER_NAME || 'Urii Handmade').trim();

  if (!apiKey) return null;
  if (!senderEmail) {
    throw createEmailError(
      'EMAIL_NOT_CONFIGURED',
      'Thiếu BREVO_SENDER_EMAIL hoặc EMAIL_USER để gửi email qua Brevo.',
      503
    );
  }

  const response = await fetch('https://api.brevo.com/v3/smtp/email', {
    method: 'POST',
    headers: {
      accept: 'application/json',
      'content-type': 'application/json',
      'api-key': apiKey
    },
    body: JSON.stringify({
      sender: { name: senderName, email: senderEmail },
      to: [{ email: toEmail, name: name || undefined }],
      subject,
      htmlContent
    }),
    signal: AbortSignal.timeout(HTTP_EMAIL_TIMEOUT_MS)
  });

  if (!response.ok) {
    const detail = await response.text().catch(() => '');
    console.error('[URII OTP EMAIL] Brevo API lỗi:', response.status, detail);
    throw createEmailError(
      'EMAIL_SEND_FAILED',
      'Không thể gửi email xác thực OTP qua Brevo lúc này. Vui lòng thử lại sau.',
      502
    );
  }

  const data = await response.json().catch(() => ({}));
  console.log('[URII OTP EMAIL] Đã gửi OTP qua Brevo. MessageId:', data.messageId || 'ok');
  return { success: true, provider: 'brevo', messageId: data.messageId };
}

async function sendViaResend({ toEmail, subject, htmlContent }) {
  const apiKey = (process.env.RESEND_API_KEY || '').trim();
  if (!apiKey) return null;

  const from = (process.env.RESEND_FROM || 'Urii Handmade <onboarding@resend.dev>').trim();

  const response = await fetch('https://api.resend.com/emails', {
    method: 'POST',
    headers: {
      Authorization: `Bearer ${apiKey}`,
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({
      from,
      to: [toEmail],
      subject,
      html: htmlContent
    }),
    signal: AbortSignal.timeout(HTTP_EMAIL_TIMEOUT_MS)
  });

  if (!response.ok) {
    const detail = await response.text().catch(() => '');
    console.error('[URII OTP EMAIL] Resend API lỗi:', response.status, detail);
    throw createEmailError(
      'EMAIL_SEND_FAILED',
      'Không thể gửi email xác thực OTP qua Resend lúc này. Vui lòng thử lại sau.',
      502
    );
  }

  const data = await response.json().catch(() => ({}));
  console.log('[URII OTP EMAIL] Đã gửi OTP qua Resend. MessageId:', data.id || 'ok');
  return { success: true, provider: 'resend', messageId: data.id };
}

/**
 * Gửi email chứa mã OTP xác thực
 * Ưu tiên HTTPS API (Brevo / Resend) để hoạt động ổn định trên Railway (tránh chặn cổng SMTP 25/465/587),
 * sau đó mới fallback về Nodemailer SMTP với timeout nhanh.
 * @param {string} toEmail Email người nhận
 * @param {string} name Tên người nhận
 * @param {string} otp Mã OTP 6 chữ số
 * @param {'register' | 'reset-password'} purpose Mục đích xác thực
 */
async function sendOtpEmail(toEmail, name, otp, purpose = 'register', options = {}) {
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
        © ${new Date().getFullYear()} Urii Handmade. Tất cả các quyền được bảo lưu.
      </p>
    </div>
  `;

  try {
    const brevoResult = await sendViaBrevo({ toEmail, name, subject, htmlContent });
    if (brevoResult) return brevoResult;

    const resendResult = await sendViaResend({ toEmail, subject, htmlContent });
    if (resendResult) return resendResult;
  } catch (error) {
    if (error.code && error.httpStatus) throw error;
    console.error('[URII OTP EMAIL] Gửi email qua HTTPS API thất bại:', error.name, error.message);
    throw createEmailError(
      'EMAIL_SEND_FAILED',
      'Không thể gửi email xác thực OTP lúc này. Vui lòng thử lại sau.',
      502
    );
  }

  const transporter = createTransporter();

  if (!transporter) {
    console.warn('[URII OTP EMAIL] Email chưa được cấu hình (thiếu BREVO_API_KEY / RESEND_API_KEY / EMAIL_USER + EMAIL_APP_PASSWORD).');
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
      from: `"Urii Handmade" <${process.env.EMAIL_USER}>`,
      to: toEmail,
      subject,
      html: htmlContent
    });
    console.log('[URII OTP EMAIL] Email đã được gửi thành công qua SMTP. MessageId:', info.messageId);
    return { success: true, provider: 'smtp', messageId: info.messageId };
  } catch (error) {
    const errCode = error.code || 'SMTP_ERROR';
    console.error('[URII OTP EMAIL] Gửi email SMTP thất bại:', errCode, error.message);
    const isNetworkBlockedOrTimeout = ['ETIMEDOUT', 'ECONNECTION', 'ENETUNREACH', 'ECONNREFUSED', 'ESOCKET'].includes(errCode)
      || /timeout/i.test(error.message || '');
    if (isNetworkBlockedOrTimeout) {
      console.error('[URII OTP EMAIL] Gợi ý: Railway có thể đang chặn cổng SMTP (25/465/587). Hãy cấu hình BREVO_API_KEY hoặc RESEND_API_KEY để gửi qua HTTPS (port 443).');
      throw createEmailError(
        'SMTP_BLOCKED_OR_TIMEOUT',
        'Máy chủ không kết nối được dịch vụ gửi email (cổng SMTP bị chặn hoặc hết thời gian chờ). Vui lòng cấu hình BREVO_API_KEY hoặc RESEND_API_KEY trên Railway.',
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
