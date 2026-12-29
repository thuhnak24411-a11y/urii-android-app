const express = require('express');
const controller = require('../controllers/reviewController');
const { authenticate, optionalAuthenticate, requireCustomerOnly } = require('../middleware/auth');

const router = express.Router();

router.get('/', optionalAuthenticate, controller.getAllReviews);
router.get('/product/:productId', optionalAuthenticate, controller.getProductReviews);
router.get('/products/:productId', optionalAuthenticate, controller.getProductReviews);

router.get('/mine', authenticate, requireCustomerOnly, controller.getMyReviews);
router.get('/eligible-orders', authenticate, requireCustomerOnly, controller.getEligibleOrders);
router.post('/', authenticate, requireCustomerOnly, controller.createReview);
router.post('/:id/like', authenticate, controller.toggleReviewLike);
router.post('/:id/replies', authenticate, controller.createReviewReply);

router.get('/:productId', optionalAuthenticate, controller.getProductReviews);

module.exports = router;
