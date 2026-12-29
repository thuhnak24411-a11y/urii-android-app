const express = require('express');
const router = express.Router();
const rewardsController = require('../controllers/rewardsController');
const { authenticate } = require('../middleware/auth');

router.get('/me', authenticate, rewardsController.getMyRewards);
router.post('/check-in', authenticate, rewardsController.dailyCheckIn);
router.post('/game-reward', authenticate, rewardsController.awardGameReward);

module.exports = router;
