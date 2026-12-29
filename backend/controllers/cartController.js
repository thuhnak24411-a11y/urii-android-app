const { randomUUID } = require('node:crypto');
const mongoose = require('mongoose');
const Cart = require('../models/Cart');
const Product = require('../models/Product');
const User = require('../models/User');
const { buildCartResponse, getProductPrice, normalizeCartItem } = require('../utils/commerceFixtures');

async function getCustomerId(req, res) {
  const id = req.auth?.id;
  if (!mongoose.isValidObjectId(id)) {
    res.status(401).json({ message: 'Phiên đăng nhập khách hàng không hợp lệ.' });
    return null;
  }
  const userExists = await User.exists({ _id: id, role: { $in: ['user', 'admin'] } });
  if (!userExists) {
    res.status(401).json({ message: 'Tài khoản khách hàng không còn tồn tại.' });
    return null;
  }
  return id;
}

async function getOrCreateCart(userId) {
  return Cart.findOneAndUpdate(
    { userId },
    { $setOnInsert: { userId, items: [] } },
    { new: true, upsert: true, setDefaultsOnInsert: true }
  );
}

function isValidBody(body, allowedKeys) {
  return body && typeof body === 'object' && !Array.isArray(body)
    && Object.keys(body).every((key) => allowedKeys.includes(key));
}

function sendCartError(res, error) {
  if (error instanceof RangeError || error instanceof TypeError) {
    res.status(400).json({ message: error.message });
    return;
  }
  if (error.name === 'VersionError') {
    res.status(409).json({ message: 'Giỏ hàng vừa được cập nhật ở nơi khác. Vui lòng tải lại.' });
    return;
  }
  console.error('Lỗi xử lý giỏ hàng:', error);
  res.status(500).json({ message: 'Không thể cập nhật giỏ hàng.' });
}

exports.getCart = async (req, res) => {
  try {
    const userId = await getCustomerId(req, res);
    if (!userId) return;
    const cart = await Cart.findOne({ userId }).lean() || { userId, items: [] };
    const products = cart.items.length
      ? await Product.find({ id: { $in: cart.items.map((item) => item.productId) } }).lean()
      : [];
    res.json(buildCartResponse(cart, products));
  } catch (error) {
    sendCartError(res, error);
  }
};

exports.addItem = async (req, res) => {
  const rawBody = req.body && typeof req.body === 'object' && !Array.isArray(req.body) ? req.body : {};
  const qty = rawBody.quantity === undefined || rawBody.quantity === null ? 1 : Number(rawBody.quantity);
  const selectedFlag = rawBody.selected === undefined || rawBody.selected === null ? true : rawBody.selected;
  if (!isValidBody(rawBody, ['productId', 'variantIndex', 'variantName', 'quantity', 'selected'])
    || typeof rawBody.productId !== 'string'
    || !rawBody.productId.trim()
    || !Number.isInteger(qty)
    || qty < 1
    || (rawBody.variantIndex !== undefined && rawBody.variantIndex !== null
      && !Number.isInteger(rawBody.variantIndex))
    || (rawBody.variantName !== undefined && rawBody.variantName !== null
      && typeof rawBody.variantName !== 'string')
    || typeof selectedFlag !== 'boolean') {
    res.status(400).json({ message: 'Thông tin sản phẩm trong giỏ hàng không hợp lệ.' });
    return;
  }

  try {
    const userId = await getCustomerId(req, res);
    if (!userId) return;
    const rawPid = rawBody.productId.trim();
    const lookupOr = [{ id: rawPid }, { slug: rawPid }];
    if (mongoose.isValidObjectId(rawPid)) lookupOr.push({ _id: rawPid });
    const product = await Product.findOne({ $or: lookupOr }).lean();
    if (!product) {
      res.status(404).json({ message: 'Không tìm thấy sản phẩm.' });
      return;
    }

    const variants = Array.isArray(product.variants) ? product.variants : [];
    let variantIndex = null;
    if (variants.length > 0) {
      if (Number.isInteger(rawBody.variantIndex) && rawBody.variantIndex >= 0 && rawBody.variantIndex < variants.length) {
        variantIndex = rawBody.variantIndex;
      } else if (typeof rawBody.variantName === 'string' && rawBody.variantName.trim()) {
        variantIndex = variants.findIndex((variant) => variant.name === rawBody.variantName.trim());
      } else {
        variantIndex = 0;
      }
      if (variantIndex === -1) variantIndex = 0;
    }
    const normalized = normalizeCartItem({
      ...rawBody,
      productId: product.id,
      quantity: qty,
      variantIndex,
      itemId: randomUUID(),
      selected: selectedFlag
    }, product);
    const cart = await getOrCreateCart(userId);
    const existing = cart.items.find((item) => (
      item.productId === normalized.productId
      && item.variantIndex === normalized.variantIndex
    ));
    if (existing) {
      const newQuantity = existing.quantity + normalized.quantity;
      if (newQuantity > getProductPrice(product, normalized.variantIndex).stock) {
        throw new RangeError(`Sản phẩm "${product.name}" không đủ tồn kho cho số lượng yêu cầu.`);
      }
      existing.quantity = newQuantity;
      existing.selected = normalized.selected;
    } else {
      cart.items.push(normalized);
    }
    await cart.save();
    const products = await Product.find({ id: { $in: cart.items.map((item) => item.productId) } }).lean();
    res.status(existing ? 200 : 201).json(buildCartResponse(cart, products));
  } catch (error) {
    sendCartError(res, error);
  }
};

exports.updateItem = async (req, res) => {
  if (!isValidBody(req.body, ['quantity', 'selected', 'variantIndex', 'variantName'])
    || Object.keys(req.body).length === 0
    || (req.body.quantity !== undefined && !Number.isInteger(req.body.quantity))
    || (req.body.selected !== undefined && typeof req.body.selected !== 'boolean')
    || (req.body.variantIndex !== undefined && req.body.variantIndex !== null
      && !Number.isInteger(req.body.variantIndex))
    || (req.body.variantName !== undefined && req.body.variantName !== null
      && typeof req.body.variantName !== 'string')) {
    res.status(400).json({ message: 'Thông tin cập nhật giỏ hàng không hợp lệ.' });
    return;
  }

  try {
    const userId = await getCustomerId(req, res);
    if (!userId) return;
    const cart = await Cart.findOne({ userId });
    const item = cart?.items.find((entry) => entry.itemId === req.params.itemId);
    if (!item) {
      res.status(404).json({ message: 'Không tìm thấy sản phẩm trong giỏ hàng.' });
      return;
    }
    const product = await Product.findOne({ id: item.productId }).lean();
    if (!product) {
      res.status(409).json({ message: 'Sản phẩm trong giỏ hàng hiện không còn tồn tại.' });
      return;
    }
    if (req.body.variantIndex !== undefined || req.body.variantName !== undefined) {
      const variantIndex = req.body.variantName == null
        ? req.body.variantIndex
        : Array.isArray(product.variants)
          ? product.variants.findIndex((variant) => variant.name === req.body.variantName)
          : -1;
      if (variantIndex === -1) {
        res.status(400).json({ message: 'Không tìm thấy phân loại sản phẩm.' });
        return;
      }
      const normalized = normalizeCartItem({
        ...item.toObject(),
        variantIndex,
        quantity: req.body.quantity ?? item.quantity
      }, product);
      const matching = cart.items.find((entry) => (
        entry.itemId !== item.itemId
        && entry.productId === item.productId
        && entry.variantIndex === normalized.variantIndex
      ));
      if (matching) {
        const mergedQuantity = matching.quantity + normalized.quantity;
        normalizeCartItem({ ...matching.toObject(), quantity: mergedQuantity }, product);
        matching.quantity = mergedQuantity;
        matching.selected = matching.selected || item.selected;
        cart.items = cart.items.filter((entry) => entry.itemId !== item.itemId);
      } else {
        item.variantIndex = normalized.variantIndex;
        item.quantity = normalized.quantity;
      }
    }
    if (req.body.quantity !== undefined) {
      const currentItem = cart.items.find((entry) => entry.itemId === req.params.itemId);
      if (currentItem) {
        normalizeCartItem({ ...currentItem.toObject(), quantity: req.body.quantity }, product);
        currentItem.quantity = req.body.quantity;
      }
    }
    if (req.body.selected !== undefined) {
      const currentItem = cart.items.find((entry) => entry.itemId === req.params.itemId);
      if (currentItem) currentItem.selected = req.body.selected;
    }
    await cart.save();
    const products = await Product.find({ id: { $in: cart.items.map((entry) => entry.productId) } }).lean();
    res.json(buildCartResponse(cart, products));
  } catch (error) {
    sendCartError(res, error);
  }
};

exports.removeItem = async (req, res) => {
  try {
    const userId = await getCustomerId(req, res);
    if (!userId) return;
    const cart = await getOrCreateCart(userId);
    const hasItem = cart.items.some((item) => item.itemId === req.params.itemId);
    if (hasItem) {
      cart.items = cart.items.filter((item) => item.itemId !== req.params.itemId);
      await cart.save();
    }
    const products = await Product.find({ id: { $in: cart.items.map((item) => item.productId) } }).lean();
    res.json(buildCartResponse(cart, products));
  } catch (error) {
    sendCartError(res, error);
  }
};

exports.clearCart = async (req, res) => {
  try {
    const userId = await getCustomerId(req, res);
    if (!userId) return;
    const cart = await getOrCreateCart(userId);
    cart.items = [];
    await cart.save();
    res.json(buildCartResponse(cart, []));
  } catch (error) {
    sendCartError(res, error);
  }
};
