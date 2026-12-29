const mongoose = require('mongoose');

const uploadedImageSchema = new mongoose.Schema({
  fileName: { type: String, required: true, unique: true, index: true },
  mimeType: { type: String, required: true },
  data: { type: Buffer, required: true },
  size: { type: Number, required: true },
  uploadedBy: { type: mongoose.Schema.Types.ObjectId, ref: 'User', default: null }
}, { timestamps: true });

module.exports = mongoose.model('UploadedImage', uploadedImageSchema, 'uploaded_images');
