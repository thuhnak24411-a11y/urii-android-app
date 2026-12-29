const fs = require('node:fs');
const path = require('node:path');
const { randomUUID } = require('node:crypto');
const mongoose = require('mongoose');
const UploadedImage = require('../models/UploadedImage');

const MIME_TO_EXT = {
  'image/png': 'png',
  'image/jpeg': 'jpg',
  'image/jpg': 'jpg',
  'image/webp': 'webp',
  'image/gif': 'gif'
};

const MAX_UPLOAD_BYTES = 8 * 1024 * 1024;
const UPLOAD_DIR = path.join(__dirname, '..', 'public', 'images', 'uploads');

function ensureUploadDir() {
  fs.mkdirSync(UPLOAD_DIR, { recursive: true });
}

function validateImagePayload(buffer, mimeType) {
  const normalizedMime = String(mimeType || '').toLowerCase() === 'image/jpg'
    ? 'image/jpeg'
    : String(mimeType || '').toLowerCase();
  const ext = MIME_TO_EXT[String(mimeType || '').toLowerCase()];
  if (!ext) {
    throw new Error('Định dạng ảnh không được hỗ trợ (chỉ nhận PNG, JPG, WEBP, GIF).');
  }
  if (!Buffer.isBuffer(buffer) || buffer.length === 0 || buffer.length > MAX_UPLOAD_BYTES) {
    throw new Error('Kích thước ảnh không hợp lệ (tối đa 8MB).');
  }
  return { ext, normalizedMime };
}

function writeFileBestEffort(fileName, buffer) {
  try {
    ensureUploadDir();
    fs.writeFileSync(path.join(UPLOAD_DIR, fileName), buffer);
  } catch (err) {
    console.warn('Không thể ghi cache ảnh ra đĩa:', err.message);
  }
}

function saveImageBuffer(buffer, mimeType) {
  const { ext } = validateImagePayload(buffer, mimeType);
  const fileName = `${randomUUID()}.${ext}`;
  writeFileBestEffort(fileName, buffer);
  return `/images/uploads/${fileName}`;
}

async function saveImageBufferPersistent(buffer, mimeType, uploadedBy = null) {
  const { ext, normalizedMime } = validateImagePayload(buffer, mimeType);
  const fileName = `${randomUUID()}.${ext}`;
  writeFileBestEffort(fileName, buffer);
  if (mongoose.connection.readyState === 1) {
    await UploadedImage.create({
      fileName,
      mimeType: normalizedMime,
      data: buffer,
      size: buffer.length,
      uploadedBy: mongoose.isValidObjectId(uploadedBy) ? uploadedBy : null
    });
  }
  return `/images/uploads/${fileName}`;
}

function isDataImageUrl(value) {
  return typeof value === 'string' && /^data:image\/(?:png|jpe?g|webp|gif);base64,/i.test(value.trim());
}

function parseDataUrl(dataUrl) {
  const match = /^data:(image\/(?:png|jpe?g|webp|gif));base64,([A-Za-z0-9+/=\s]+)$/i.exec(String(dataUrl || '').trim());
  if (!match) {
    throw new Error('Dữ liệu ảnh base64 không hợp lệ.');
  }
  return { buffer: Buffer.from(match[2], 'base64'), mimeType: match[1] };
}

function saveDataUrlImage(dataUrl) {
  const { buffer, mimeType } = parseDataUrl(dataUrl);
  return saveImageBuffer(buffer, mimeType);
}

async function saveDataUrlImagePersistent(dataUrl, uploadedBy = null) {
  const { buffer, mimeType } = parseDataUrl(dataUrl);
  return saveImageBufferPersistent(buffer, mimeType, uploadedBy);
}

function parseMultipartImage(buffer, contentType) {
  const boundaryMatch = /boundary=(?:"([^"]+)"|([^;]+))/i.exec(contentType || '');
  const boundary = boundaryMatch ? (boundaryMatch[1] || boundaryMatch[2]).trim() : '';
  if (!boundary) {
    throw new Error('Thiếu boundary trong multipart/form-data.');
  }

  const delimiter = Buffer.from(`--${boundary}`);
  const headerSeparator = Buffer.from('\r\n\r\n');
  let searchIndex = 0;

  while (searchIndex < buffer.length) {
    const partStart = buffer.indexOf(delimiter, searchIndex);
    if (partStart === -1) break;
    const contentStart = partStart + delimiter.length;
    if (buffer.subarray(contentStart, contentStart + 2).equals(Buffer.from('--'))) {
      break;
    }
    const headersStart = contentStart + (buffer.subarray(contentStart, contentStart + 2).equals(Buffer.from('\r\n')) ? 2 : 0);
    const headersEnd = buffer.indexOf(headerSeparator, headersStart);
    if (headersEnd === -1) break;

    const rawHeaders = buffer.subarray(headersStart, headersEnd).toString('utf8');
    const bodyStart = headersEnd + headerSeparator.length;
    const nextPart = buffer.indexOf(delimiter, bodyStart);
    if (nextPart === -1) break;
    const bodyEnd = buffer.subarray(nextPart - 2, nextPart).equals(Buffer.from('\r\n')) ? nextPart - 2 : nextPart;

    const mimeMatch = /content-type:\s*([^\r\n;]+)/i.exec(rawHeaders);
    const filenameMatch = /filename="([^"]*)"/i.exec(rawHeaders);
    if (filenameMatch && mimeMatch) {
      return {
        buffer: buffer.subarray(bodyStart, bodyEnd),
        mimeType: mimeMatch[1].trim().toLowerCase()
      };
    }

    searchIndex = nextPart;
  }

  throw new Error('Không tìm thấy file ảnh trong dữ liệu tải lên.');
}

async function serveUploadedImageFallback(req, res, next) {
  const fileName = path.basename(String(req.params.fileName || '').trim());
  if (!fileName || fileName.includes('..') || !/^[a-zA-Z0-9._-]+$/.test(fileName)) {
    return next();
  }
  const diskPath = path.join(UPLOAD_DIR, fileName);
  if (fs.existsSync(diskPath)) {
    return next();
  }
  if (mongoose.connection.readyState !== 1) {
    return next();
  }
  try {
    const doc = await UploadedImage.findOne({ fileName }).lean();
    if (!doc || !doc.data) {
      return next();
    }
    const buf = Buffer.isBuffer(doc.data) ? doc.data : Buffer.from(doc.data.buffer || doc.data);
    writeFileBestEffort(fileName, buf);
    res.setHeader('Content-Type', doc.mimeType || 'image/jpeg');
    res.setHeader('Cache-Control', 'public, max-age=86400');
    res.send(buf);
  } catch (err) {
    console.error('Lỗi đọc ảnh từ MongoDB:', err);
    return next();
  }
}

module.exports = {
  isDataImageUrl,
  saveDataUrlImage,
  saveDataUrlImagePersistent,
  saveImageBuffer,
  saveImageBufferPersistent,
  parseMultipartImage,
  serveUploadedImageFallback
};
