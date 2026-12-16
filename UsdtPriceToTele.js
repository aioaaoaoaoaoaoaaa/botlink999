const TELEGRAM_BOT_TOKEN = "DÁN_BOT_TOKEN_CỦA_BẠN";
const TELEGRAM_CHAT_ID = "DÁN_CHAT_ID_CỦA_BẠN";

function checkUsdtPrice() {
  const buyPrice = getP2PPrice("SELL"); // Merchant bán = giá bạn Mua trên app
  const sellPrice = getP2PPrice("BUY"); // Merchant mua = giá bạn Bán trên app

  const text =
    `💵 <b>Giá USDT/VND (Binance P2P)</b>\n` +
    `<code>Mua:</code> ${Number(buyPrice).toLocaleString("vi-VN")} đ\n` +
    `<code>Bán:</code> ${Number(sellPrice).toLocaleString("vi-VN")} đ`;

  sendTelegram(text);
}

function getP2PPrice(tradeType) {
  const res = UrlFetchApp.fetch("https://p2p.binance.com/bapi/c2c/v2/friendly/c2c/adv/search", {
    method: "post",
    contentType: "application/json",
    payload: JSON.stringify({
      asset: "USDT",
      fiat: "VND",
      tradeType: tradeType,
      page: 1,
      rows: 1,
    }),
  });
  const json = JSON.parse(res.getContentText());
  return json.data[0].adv.price;
}

function sendTelegram(text) {
  const url = `https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/sendMessage`;
  UrlFetchApp.fetch(url, {
    method: "post",
    contentType: "application/json",
    payload: JSON.stringify({
      chat_id: TELEGRAM_CHAT_ID,
      text: text,
      parse_mode: "HTML",
    }),
  });
}
