const mongoose = require('mongoose');
const User = require('../models/User');

const DAILY_CHECK_IN_REWARDS = [100, 150, 200, 250, 300, 400, 600];
const DAILY_GAME_COINS_CAP = 1000;
const MAX_SINGLE_GAME_REWARD = 600;
const MAX_HISTORY_ITEMS = 40;

function todayVietnam() {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Ho_Chi_Minh',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).formatToParts(new Date());
  const y = parts.find((p) => p.type === 'year')?.value || '2026';
  const m = parts.find((p) => p.type === 'month')?.value || '01';
  const d = parts.find((p) => p.type === 'day')?.value || '01';
  return `${y}-${m}-${d}`;
}

function yesterdayVietnam() {
  const d = new Date(Date.now() - 24 * 60 * 60 * 1000);
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Asia/Ho_Chi_Minh',
    year: 'numeric',
    month: '2-digit',
    day: '2-digit'
  }).formatToParts(d);
  const y = parts.find((p) => p.type === 'year')?.value || '2026';
  const m = parts.find((p) => p.type === 'month')?.value || '01';
  const day = parts.find((p) => p.type === 'day')?.value || '01';
  return `${y}-${m}-${day}`;
}

function rewardForStreakIndex(dayIndex) {
  return DAILY_CHECK_IN_REWARDS[((dayIndex % 7) + 7) % 7];
}

function formatRewardsSnapshot(user) {
  const today = todayVietnam();
  const checkedInToday = user.lastCheckInDate === today;
  const streak = Math.max(0, Number(user.checkInStreak || 0));
  const nextIndex = checkedInToday ? Math.max(0, streak - 1) : streak;
  const dailyGameCoinsEarned = user.dailyGameCoinsDate === today
    ? Math.max(0, Number(user.dailyGameCoinsEarned || 0))
    : 0;
  return {
    coins: Math.max(0, Number(user.coins || 0)),
    streak,
    checkedInToday,
    nextCheckInReward: rewardForStreakIndex(nextIndex),
    dailyGameCoinsEarned,
    dailyGameCoinsCap: DAILY_GAME_COINS_CAP,
    history: Array.isArray(user.coinHistory) ? user.coinHistory.slice(0, 20) : []
  };
}

exports.getMyRewards = async (req, res) => {
  const userId = req.auth?.id;
  if (!mongoose.isValidObjectId(userId)) {
    res.status(401).json({ message: 'Phiên đăng nhập không hợp lệ.' });
    return;
  }
  try {
    const user = await User.findById(userId)
      .select('coins checkInStreak lastCheckInDate dailyGameCoinsDate dailyGameCoinsEarned coinHistory')
      .lean();
    if (!user) {
      res.status(404).json({ message: 'Không tìm thấy người dùng.' });
      return;
    }
    res.json(formatRewardsSnapshot(user));
  } catch (error) {
    console.error('Lỗi tải Xu Urii:', error);
    res.status(500).json({ message: 'Không thể tải thông tin Xu Urii.' });
  }
};

exports.dailyCheckIn = async (req, res) => {
  const userId = req.auth?.id;
  if (!mongoose.isValidObjectId(userId)) {
    res.status(401).json({ message: 'Phiên đăng nhập không hợp lệ.' });
    return;
  }
  try {
    const today = todayVietnam();
    const yesterday = yesterdayVietnam();
    const user = await User.findById(userId)
      .select('coins checkInStreak lastCheckInDate dailyGameCoinsDate dailyGameCoinsEarned coinHistory');
    if (!user) {
      res.status(404).json({ message: 'Không tìm thấy người dùng.' });
      return;
    }
    if (user.lastCheckInDate === today) {
      res.json({
        awarded: 0,
        message: 'Bạn đã điểm danh hôm nay rồi!',
        ...formatRewardsSnapshot(user.toObject())
      });
      return;
    }

    const nextStreak = user.lastCheckInDate === yesterday
      ? (Number(user.checkInStreak || 0) + 1)
      : 1;
    const reward = rewardForStreakIndex(nextStreak - 1);

    user.coins = Math.max(0, Number(user.coins || 0)) + reward;
    user.checkInStreak = nextStreak;
    user.lastCheckInDate = today;
    user.coinHistory = [
      { type: 'check_in', amount: reward, note: `Điểm danh ngày ${nextStreak}`, createdAt: new Date() },
      ...(user.coinHistory || [])
    ].slice(0, MAX_HISTORY_ITEMS);
    await user.save();

    res.json({
      awarded: reward,
      message: `Điểm danh thành công! +${reward} Xu Urii`,
      ...formatRewardsSnapshot(user.toObject())
    });
  } catch (error) {
    console.error('Lỗi điểm danh nhận xu:', error);
    res.status(500).json({ message: 'Không thể điểm danh lúc này.' });
  }
};

exports.awardGameReward = async (req, res) => {
  const userId = req.auth?.id;
  if (!mongoose.isValidObjectId(userId)) {
    res.status(401).json({ message: 'Phiên đăng nhập không hợp lệ.' });
    return;
  }
  const requested = Math.floor(Number(req.body?.amount || 0));
  const gameName = String(req.body?.game || 'Urii Game').trim().slice(0, 60);
  if (!Number.isFinite(requested) || requested <= 0 || requested > MAX_SINGLE_GAME_REWARD) {
    res.status(400).json({ message: 'Số xu thưởng không hợp lệ.' });
    return;
  }
  try {
    const today = todayVietnam();
    const user = await User.findById(userId)
      .select('coins checkInStreak lastCheckInDate dailyGameCoinsDate dailyGameCoinsEarned coinHistory');
    if (!user) {
      res.status(404).json({ message: 'Không tìm thấy người dùng.' });
      return;
    }

    const earnedToday = user.dailyGameCoinsDate === today ? Math.max(0, Number(user.dailyGameCoinsEarned || 0)) : 0;
    const remaining = Math.max(0, DAILY_GAME_COINS_CAP - earnedToday);
    const awarded = Math.min(requested, remaining);

    if (awarded > 0) {
      user.coins = Math.max(0, Number(user.coins || 0)) + awarded;
      user.dailyGameCoinsDate = today;
      user.dailyGameCoinsEarned = earnedToday + awarded;
      user.coinHistory = [
        { type: 'game', amount: awarded, note: `Thưởng ${gameName}`, createdAt: new Date() },
        ...(user.coinHistory || [])
      ].slice(0, MAX_HISTORY_ITEMS);
      await user.save();
    }

    res.json({
      awarded,
      message: awarded > 0
        ? `Nhận +${awarded} Xu từ ${gameName}!`
        : 'Bạn đã đạt giới hạn 1.000 Xu trò chơi hôm nay.',
      ...formatRewardsSnapshot(user.toObject())
    });
  } catch (error) {
    console.error('Lỗi cộng xu trò chơi:', error);
    res.status(500).json({ message: 'Không thể cộng xu trò chơi.' });
  }
};
