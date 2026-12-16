const TELEGRAM_BOT_TOKEN = "DÁN_BOT_TOKEN_CỦA_BẠN";
const TELEGRAM_CHAT_ID = "DÁN_CHAT_ID_CỦA_BẠN";

function checkNewEmails() {
    const props = PropertiesService.getScriptProperties();
    let lastTime = Number(props.getProperty("LAST_EMAIL_TIME") || 0);

    // Lần đầu chạy: lưu mốc thời gian hiện tại để tránh gửi lại toàn bộ mail cũ
    if (!lastTime) {
        props.setProperty("LAST_EMAIL_TIME", String(Date.now()));
        return;
    }

    const threads = GmailApp.search("in:inbox is:unread", 0, 10);
    let maxTime = lastTime;

    for (let i = threads.length - 1; i >= 0; i--) {
        const messages = threads[i].getMessages();
        for (const msg of messages) {
            const msgTime = msg.getDate().getTime();
            if (msgTime <= lastTime) continue;

            const from = escapeHtml(msg.getFrom());
            const subject = escapeHtml(msg.getSubject() || "(Không có tiêu đề)");
            const body = escapeHtml(msg.getPlainBody().trim().slice(0, 500));

            const text =
                `📧 <b>Gmail mới</b>\n` +
                `<b>Từ:</b> ${from}\n` +
                `<b>Tiêu đề:</b> ${subject}\n\n` +
                `${body}`;

            sendTelegram(text);
            if (msgTime > maxTime) maxTime = msgTime;
        }
    }

    if (maxTime > lastTime) {
        props.setProperty("LAST_EMAIL_TIME", String(maxTime));
    }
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

function escapeHtml(str) {
    return String(str)
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;");
}