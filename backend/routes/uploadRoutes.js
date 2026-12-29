const express = require('express');
const { optionalAuthenticate } = require('../middleware/auth');
const {
  isDataImageUrl,
  saveDataUrlImagePersistent,
  saveImageBufferPersistent,
  parseMultipartImage
} = require('../utils/imageUpload');

const router = express.Router();
const MAX_STREAM_BYTES = 10 * 1024 * 1024;

function readRawBody(req) {
  return new Promise((resolve, reject) => {
    const chunks = [];
    let total = 0;
    req.on('data', (chunk) => {
      total += chunk.length;
      if (total > MAX_STREAM_BYTES) {
        reject(new Error('Request vượt quá dung lượng cho phép.'));
        req.destroy();
        return;
      }
      chunks.push(chunk);
    });
    req.on('end', () => resolve(Buffer.concat(chunks)));
    req.on('error', reject);
  });
}

async function handleImageUpload(req, res) {
  try {
    const contentType = String(req.get?.('content-type') || req.headers?.['content-type'] || '').toLowerCase();
    const uploadedBy = req.auth?.id || null;

    if (req.body && typeof req.body === 'object' && !Buffer.isBuffer(req.body)) {
      const candidate = req.body.image || req.body.imageUrl || req.body.dataUrl || req.body.file;
      if (isDataImageUrl(candidate)) {
        const imageUrl = await saveDataUrlImagePersistent(candidate, uploadedBy);
        res.status(201).json({ imageUrl, url: imageUrl });
        return;
      }
    }

    if (contentType.startsWith('multipart/form-data')) {
      const rawBuffer = Buffer.isBuffer(req.body) ? req.body : await readRawBody(req);
      const { buffer, mimeType } = parseMultipartImage(rawBuffer, contentType);
      const imageUrl = await saveImageBufferPersistent(buffer, mimeType, uploadedBy);
      res.status(201).json({ imageUrl, url: imageUrl });
      return;
    }

    if (/^image\/(?:png|jpe?g|webp|gif)\b/.test(contentType)) {
      const rawBuffer = Buffer.isBuffer(req.body) ? req.body : await readRawBody(req);
      const mimeType = contentType.split(';')[0].trim();
      const imageUrl = await saveImageBufferPersistent(rawBuffer, mimeType, uploadedBy);
      res.status(201).json({ imageUrl, url: imageUrl });
      return;
    }

    res.status(400).json({
      message: 'Vui lòng tải lên file ảnh (multipart/form-data) hoặc gửi dữ liệu ảnh base64 (data:image/...).'
    });
  } catch (error) {
    res.status(400).json({ message: error.message || 'Không thể tải ảnh lên.' });
  }
}

router.post('/', optionalAuthenticate, handleImageUpload);

module.exports = router;
module.exports.handleImageUpload = handleImageUpload;
