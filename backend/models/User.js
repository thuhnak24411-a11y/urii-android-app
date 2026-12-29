const mongoose = require('mongoose');
const userSchema = new mongoose.Schema({
  name: { type: String, required: true, trim: true },
  joinDate: String,
  avatar: String,
  cover: String,
  bio: { type: String, trim: true, maxlength: 300 },
  orders: Number,
  maps: Number,
  phone: String,
  email: { type: String, required: true, unique: true, lowercase: true, trim: true },
  birth: String,
  address: String,
  interests: { type: String, trim: true, maxlength: 500 },
  gender: {
    type: String,
    enum: ['', 'male', 'female', 'other', 'prefer_not_to_say']
  },
  role: { type: String, enum: ['user', 'admin'], default: 'user' },
  status: { type: String, enum: ['active', 'pending_verify', 'locked'], default: 'active' },
  sessionVersion: { type: Number, default: 0, select: false },
  authProviders: {
    type: [{ type: String, enum: ['password', 'google', 'facebook'] }],
    default: []
  },
  oauthAccounts: [{
    provider: { type: String, enum: ['google', 'facebook'], required: true },
    providerUserId: { type: String, required: true }
  }],
  coins: { type: Number, default: 0, min: 0 },
  checkInStreak: { type: Number, default: 0, min: 0 },
  lastCheckInDate: { type: String, default: '' },
  dailyGameCoinsDate: { type: String, default: '' },
  dailyGameCoinsEarned: { type: Number, default: 0, min: 0 },
  coinHistory: {
    type: [{
      type: { type: String, enum: ['check_in', 'game', 'order_spend', 'bonus'], default: 'bonus' },
      amount: { type: Number, required: true },
      note: { type: String, default: '' },
      createdAt: { type: Date, default: Date.now }
    }],
    default: []
  },
  savedAddresses: {
    type: [{
      id: { type: String, required: true },
      receiverName: { type: String, required: true, trim: true },
      phone: { type: String, required: true, trim: true },
      detail: { type: String, default: '', trim: true },
      ward: { type: String, default: '', trim: true },
      province: { type: String, default: '', trim: true },
      fullAddress: { type: String, required: true, trim: true },
      isDefault: { type: Boolean, default: false }
    }],
    default: []
  },
  settings: {
    themeMode: { type: String, enum: ['system', 'light', 'dark'], default: 'system' },
    language: { type: String, enum: ['vi', 'en'], default: 'vi' },
    notifOrders: { type: Boolean, default: true },
    notifPromo: { type: Boolean, default: true },
    notifCommunity: { type: Boolean, default: true },
    gameSoundEnabled: { type: Boolean, default: true }
  },
  password: {
    type: String,
    required() {
      return !this.authProviders.some((provider) => provider === 'google' || provider === 'facebook');
    },
    select: false
  }
}, { timestamps: true });
userSchema.statics.findAccountSession = function (id) {
  if (!mongoose.isObjectIdOrHexString(id)) return null;
  return this.findById(id).select('status +sessionVersion').lean();
};

module.exports = mongoose.model('User', userSchema);