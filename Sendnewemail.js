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

            const rawFrom = msg.getFrom().trim();
            const match = rawFrom.match(/^(.*?)<([^>]+)>$/);
            let fromLine;
            if (match) {
                const name = match[1].trim().replace(/^["']+|["']+$/g, "").trim();
                const email = match[2].trim();
                fromLine = name
                    ? `<code>${escapeHtml(name)}</code> - ${escapeHtml(email)}`
                    : escapeHtml(email);
            } else {
                fromLine = escapeHtml(rawFrom);
            }

            const subject = escapeHtml(msg.getSubject() || "Không có tiêu đề");
            const rawBody = msg.getPlainBody().trim();
            const header =
                `${fromLine}\n` +
                `<code>Title:</code> ${subject}\n` +
                `<code>Content:</code>\n`;

            const CHUNK_SIZE = 3500;
            if (!rawBody) {
                sendTelegram(header);
            } else {
                for (let offset = 0; offset < rawBody.length; offset += CHUNK_SIZE) {
                    const part = escapeHtml(rawBody.slice(offset, offset + CHUNK_SIZE));
                    const text = offset === 0 ? header + part : part;
                    sendTelegram(text);
                }
            }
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