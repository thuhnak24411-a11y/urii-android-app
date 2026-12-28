require('dotenv').config();
const mongoose = require('mongoose');
const fs = require('fs');
const path = require('path');

const ChatSession = require('./models/ChatSession');
const ChatbotFaq = require('./models/ChatbotFaq');

async function upload() {
  const uri = process.env.MONGO_URI;
  if (!uri) {
    console.error('❌ Thiếu biến MONGO_URI trong file .env');
    process.exit(1);
  }

  console.log('🔄 Đang kết nối tới MongoDB Atlas...');
  await mongoose.connect(uri, { serverSelectionTimeoutMS: 15000 });
  console.log('✅ Kết nối thành công!');

  const sessionsFile = path.join(__dirname, 'data', 'chat_sessions.json');
  const faqsFile = path.join(__dirname, 'data', 'chatbot_faqs.json');

  const sessionsData = JSON.parse(fs.readFileSync(sessionsFile, 'utf8'));
  const faqsData = JSON.parse(fs.readFileSync(faqsFile, 'utf8'));

  console.log(`\n📦 Đang nạp ${sessionsData.length} phiên chat vào collection 'chatsessions'...`);
  for (const session of sessionsData) {
    await ChatSession.findOneAndUpdate(
      { sessionId: session.sessionId },
      session,
      { upsert: true, new: true, setDefaultsOnInsert: true }
    );
  }
  console.log(`✅ Đã nạp thành công ${sessionsData.length} phiên chat!`);

  console.log(`\n📦 Đang nạp ${faqsData.length} câu hỏi vào collection 'chatbotfaqs'...`);
  for (const faq of faqsData) {
    await ChatbotFaq.findOneAndUpdate(
      { id: faq.id },
      faq,
      { upsert: true, new: true, setDefaultsOnInsert: true }
    );
  }
  console.log(`✅ Đã nạp thành công ${faqsData.length} câu hỏi FAQ!`);

  console.log('\n🎉 TOÀN BỘ DỮ LIỆU CHATBOT ĐÃ ĐƯỢC UP LÊN ATLAS THÀNH CÔNG!');
  await mongoose.disconnect();
}

upload().catch((err) => {
  console.error('❌ Lỗi khi upload:', err.message);
  process.exit(1);
});
