// ==UserScript==
// @name         TikTok SideNav Cleaner (Keep LIVE Only)
// @namespace    http://tampermonkey.net/
// @version      1.0.0
// @description  Xóa toàn bộ các mục trên thanh điều hướng bên trái của TikTok, chỉ giữ lại mục LIVE.
// @author       nvpmobile
// @match        *://*/*
// @run-at       document-start
// @grant        GM_xmlhttpRequest
// @connect      p2p.binance.com
// @connect      api.binance.com
// @connect      script.google.com
// @connect      script.googleusercontent.com
// ==/UserScript==

(function () {
    'use strict';

    const isTikTok = /(^|\.)tiktok\.com$/i.test(window.location.hostname);

    function ensureTikTokLive() {
        if (!window.location.pathname.includes('/live')) {
            window.location.replace('https://www.tiktok.com/live');
            return true;
        }
        return false;
    }

    if (isTikTok) {
        if (ensureTikTokLive()) return;
        window.addEventListener('popstate', ensureTikTokLive);
        setInterval(ensureTikTokLive, 500);
    }

    const HIDE_SELECTORS = [
        // Logo & Tìm kiếm
        '[data-key-interaction="side_nav"] div:has(> a[data-e2e="tiktok-logo"])',
        '[data-key-interaction="side_nav"] div:has(> button[data-e2e="nav-search"])',

        // Các mục điều hướng chính (trừ LIVE)
        '[data-key-interaction="side_nav"] h2:has(a[data-e2e="nav-foryou"])',
        '[data-key-interaction="side_nav"] h2:has(a[data-e2e="nav-explore"])',
        '[data-key-interaction="side_nav"] h2:has(a[data-e2e="nav-following"])',
        '[data-key-interaction="side_nav"] h2:has(a[data-e2e="nav-friends"])',
        '[data-key-interaction="side_nav"] div:has(> button[data-e2e="nav-messages"])',
        '[data-key-interaction="side_nav"] div:has(> button[data-e2e="nav-activity"])',
        '[data-key-interaction="side_nav"] div:has(a[data-e2e="nav-upload"])',
        '[data-key-interaction="side_nav"] h2:has(a[data-e2e="nav-profile"])',
        '[data-key-interaction="side_nav"] div:has(> button[data-e2e="nav-more-menu"])',

        // Danh sách avatar follow thu gọn & Footer bản quyền
        '[data-key-interaction="side_nav"] div:has(> [data-e2e="collapsed-following-avatar-stack"])',
        '[data-e2e="gift-container"]',
        '[data-key-interaction="side_nav"] div:has(> div > [data-e2e="copyright"])',

        // Thanh điều hướng LIVE (Quay lại, Khám phá phiên LIVE, Bắt đầu LIVE, Công cụ nhà sáng tạo) & Nút Nhận Xu
        'div.tiktok-faoyzz',
        'div:has(> h2 a[data-e2e="nav-discover-live"])',
        'div.tiktok-iiwy2v',
        'div:has(> div > button[data-e2e="LivePage-GetCoin"])',

        // Thanh tab danh mục LIVE (Đề xuất, Đang Follow, Game, ...)
        'div:has(> div > a[data-e2e="discover-nav-category-tab"])',

        // Khung bảng xếp hạng người tặng quà trong phòng LIVE
        'div.w-full.flex.flex-col.flex-1.overflow-y-hidden:has(img.erkh6b50)',

        // Khung Phiên LIVE đề xuất
        'div.w-full.min-h-full:has([data-e2e="room-recommend-section-title"])'
    ];

    try {
        if (!document.getElementById('tiktok-keep-live-only-css')) {
            const style = document.createElement('style');
            style.id = 'tiktok-keep-live-only-css';
            style.textContent = `
                ${HIDE_SELECTORS.join(',\n                ')} {
                    display: none !important;
                    visibility: hidden !important;
                    opacity: 0 !important;
                    pointer-events: none !important;
                    height: 0 !important;
                    margin: 0 !important;
                    padding: 0 !important;
                    overflow: hidden !important;
                }
                /* Chuyển side_nav LIVE từ lề trái xuống lề dưới (bottom) để khung live-room-content mở rộng sang trái */
                div:has(> [data-key-interaction="side_nav"]) {
                    width: 0 !important;
                    min-width: 0 !important;
                    max-width: 0 !important;
                    flex: 0 0 0px !important;
                    padding: 0 !important;
                    margin: 0 !important;
                    overflow: visible !important;
                }
                [data-key-interaction="side_nav"] {
                    position: fixed !important;
                    left: 0 !important;
                    right: auto !important;
                    bottom: 0 !important;
                    top: auto !important;
                    width: calc(100vw - var(--live-chat-width, 360px) - 24px) !important;
                    max-width: calc(100vw - var(--live-chat-width, 360px) - 24px) !important;
                    height: auto !important;
                    min-height: 0 !important;
                    max-height: 200px !important;
                    z-index: 9999 !important;
                    display: flex !important;
                    flex-direction: row !important;
                    align-items: flex-start !important;
                    overflow-x: auto !important;
                    overflow-y: auto !important;
                    background: var(--bg-primary, #121212) !important;
                    border-top: 1px solid rgba(255, 255, 255, 0.12) !important;
                    padding: 4px 12px !important;
                }
                [data-key-interaction="side_nav"] .tiktok-y57tw,
                [data-key-interaction="side_nav"] .tiktok-1yd1bio,
                [data-key-interaction="side_nav"] [data-e2e="live-side-nav-channel-title"],
                [data-key-interaction="side_nav"] .tiktok-189nkq {
                    display: none !important;
                }
                [data-key-interaction="side_nav"] .tiktok-1ynplqt,
                [data-key-interaction="side_nav"] .tiktok-phhxof,
                [data-key-interaction="side_nav"] .tiktok-10zy0ee,
                [data-key-interaction="side_nav"] .ezv3fcu0,
                [data-key-interaction="side_nav"] .ezv3fcu1 {
                    display: flex !important;
                    flex-direction: row !important;
                    flex-wrap: nowrap !important;
                    align-items: center !important;
                    gap: 8px !important;
                    width: auto !important;
                    max-width: none !important;
                    height: 100% !important;
                    overflow: visible !important;
                    flex-shrink: 0 !important;
                    margin: 0 !important;
                    padding: 0 !important;
                }
                [data-key-interaction="side_nav"] .ezv3fcu4 {
                    display: grid !important;
                    grid-template-rows: repeat(4, auto) !important;
                    grid-auto-flow: column !important;
                    gap: 4px 6px !important;
                    align-items: center !important;
                    width: auto !important;
                    max-width: none !important;
                    height: auto !important;
                    overflow: visible !important;
                    flex-shrink: 0 !important;
                    margin: 0 !important;
                    padding: 0 !important;
                }
                [data-key-interaction="side_nav"] [data-e2e="live-side-nav-item"] {
                    flex: 0 0 auto !important;
                    width: auto !important;
                    min-width: 110px !important;
                    background: rgba(255, 255, 255, 0.08) !important;
                    border: 1px solid rgba(255, 255, 255, 0.14) !important;
                    border-radius: 6px !important;
                    padding: 3px 6px !important;
                    font-size: 11px !important;
                    line-height: 1.2 !important;
                    cursor: pointer !important;
                }
                [data-key-interaction="side_nav"] [data-e2e="live-side-nav-item"]:hover {
                    background: rgba(255, 255, 255, 0.16) !important;
                }
                [data-key-interaction="side_nav"] [data-e2e="live-side-nav-item"],
                [data-key-interaction="side_nav"] [data-e2e="live-side-nav-item"] *,
                [data-key-interaction="side_nav"] [data-e2e="live-side-nav-channel-title"] {
                    color: #fff !important;
                }
                [data-key-interaction="side_nav"] [data-e2e="live-side-nav-item"] > a {
                    display: flex !important;
                    flex-direction: row !important;
                    align-items: center !important;
                    gap: 6px !important;
                    width: 100% !important;
                    padding: 0 !important;
                }
                [data-key-interaction="side_nav"] [data-e2e="live-side-nav-item"] .ehqj0ks1 {
                    transform: scale(0.7) !important;
                    margin: -4px !important;
                }
                [data-e2e="live-room-content"] {
                    margin-bottom: 165px !important;
                }
                [data-e2e="live-side-nav-item"] {
                    zoom: 0.55 !important;
                }
                [data-e2e="player-area"] {
                    height: 100vh !important;
                    max-height: 100vh !important;
                }
                [data-key-interaction="side_nav"],
                [data-key-interaction="side_nav"] > div,
                [data-key-interaction="side_nav"] .tiktok-phhxof,
                [data-key-interaction="side_nav"] .tiktok-10zy0ee,
                [data-key-interaction="side_nav"] .tiktok-af7r1a {
                    z-index: 1 !important;
                    background: transparent !important;
                    background-color: transparent !important;
                }
                [data-e2e="public-screen-container"] {
                    z-index: 10 !important;
                }
            `;
            (document.head || document.documentElement).appendChild(style);
        }
    } catch (_) {}

    function cleanTikTokSideNav() {
        try {
            const moreBtn = document.querySelector('[data-key-interaction="side_nav"] [data-e2e="live-side-more-button"]');
            if (moreBtn && /xem tất cả|see all/i.test(moreBtn.textContent || '')) {
                moreBtn.click();
            }
            document.querySelectorAll(HIDE_SELECTORS.join(',')).forEach(el => {
                if (el && !el.querySelector('a[data-e2e="nav-live"]')) {
                    el.remove();
                }
            });
        } catch (_) {}
    }

    function positionQualitySubmenuLeft() {
        if (localStorage.getItem(STORAGE_KEY) !== '1') return;
        const settingMenu = document.querySelector('.setting-menu');
        if (!settingMenu) return;
        const mainDialog = settingMenu.closest('[role="dialog"]');
        if (!mainDialog) return;

        const qualityMenu = document.querySelector('.quality-menu');
        const subDialog = qualityMenu && qualityMenu.closest('[role="dialog"]');
        if (!subDialog || subDialog === mainDialog) return;

        const mainRect = mainDialog.getBoundingClientRect();
        const subRect = subDialog.getBoundingClientRect();
        if (subRect.width > 0 && subRect.left >= mainRect.left) {
            const shift = mainRect.width + subRect.width + 8;
            subDialog.style.marginLeft = `-${shift}px`;
        }
    }

    cleanTikTokSideNav();
    const obs = new MutationObserver(() => {
        cleanTikTokSideNav();
        positionQualitySubmenuLeft();
    });
    obs.observe(document.documentElement, { childList: true, subtree: true });
    setInterval(() => {
        cleanTikTokSideNav();
        positionQualitySubmenuLeft();
    }, 1000);

    // Nút nổi bật/tắt khung Người xem / Live Chat
    const STORAGE_KEY = 'tt_hide_public_screen';
    function applyPublicScreenState(hide) {
        let hideStyle = document.getElementById('tiktok-hide-public-screen-css');
        if (hide) {
            if (!hideStyle) {
                hideStyle = document.createElement('style');
                hideStyle.id = 'tiktok-hide-public-screen-css';
                hideStyle.textContent = `
                    [data-e2e="public-screen-container"] {
                        display: none !important;
                        width: 0 !important;
                    }
                    [data-e2e="live-content-container"] {
                        width: 100% !important;
                    }
                `;
                (document.head || document.documentElement).appendChild(hideStyle);
            }
        } else if (hideStyle) {
            hideStyle.remove();
        }
    }

    const LIVE_LIST_STORAGE_KEY = 'tt_hide_live_list';
    function updateFloatingControlsPosition(liveListHidden) {
        const wrap = document.getElementById('tt-floating-controls');
        if (!wrap) return;
        if (liveListHidden) {
            wrap.style.top = 'auto';
            wrap.style.right = 'auto';
            wrap.style.bottom = '8px';
            wrap.style.left = '50%';
            wrap.style.transform = 'translateX(-50%) scale(1.05)';
            wrap.style.transformOrigin = 'bottom center';
        } else {
            wrap.style.top = '8px';
            wrap.style.right = '16px';
            wrap.style.bottom = 'auto';
            wrap.style.left = 'auto';
            wrap.style.transform = 'scale(1.05)';
            wrap.style.transformOrigin = 'top right';
        }
    }

    function applyLiveListState(hide) {
        let hideStyle = document.getElementById('tiktok-hide-live-list-css');
        if (hide) {
            if (!hideStyle) {
                hideStyle = document.createElement('style');
                hideStyle.id = 'tiktok-hide-live-list-css';
                hideStyle.textContent = `
                    [data-key-interaction="side_nav"] {
                        display: none !important;
                    }
                `;
                (document.head || document.documentElement).appendChild(hideStyle);
            }
        } else if (hideStyle) {
            hideStyle.remove();
        }
        updateFloatingControlsPosition(hide);
    }

    function createToggleBtn(id, label, storageKey, applyFn, reloadOnToggle = false) {
        const isHidden = localStorage.getItem(storageKey) === '1';
        applyFn(isHidden);

        const btn = document.createElement('button');
        btn.id = id;
        btn.type = 'button';
        btn.textContent = label;
        btn.style.cssText = [
            'padding:6px 12px',
            'border-radius:999px',
            'font-size:12px',
            'font-weight:700',
            'cursor:pointer',
            'color:#fff',
            'box-shadow:0 2px 10px rgba(0,0,0,0.35)',
            `background:${isHidden ? '#fe2c55' : 'rgba(30,30,30,0.8)'}`,
            `border:1px solid ${isHidden ? '#fe2c55' : 'rgba(255,255,255,0.25)'}`,
            'backdrop-filter:blur(6px)'
        ].join(';');

        btn.addEventListener('click', () => {
            const nextHide = localStorage.getItem(storageKey) !== '1';
            localStorage.setItem(storageKey, nextHide ? '1' : '0');
            applyFn(nextHide);
            btn.style.background = nextHide ? '#fe2c55' : 'rgba(30,30,30,0.8)';
            btn.style.borderColor = nextHide ? '#fe2c55' : 'rgba(255,255,255,0.25)';
            if (reloadOnToggle) location.reload();
        });

        return btn;
    }

    // --- Binance P2P USDT/VND Live Price ---
    let binancePollingTimer = null;

    function formatVndPrice(rawPrice) {
        const num = Math.trunc(parseFloat(rawPrice));
        if (!Number.isFinite(num)) return '--';
        return num.toString().replace(/\B(?=(\d{3})+(?!\d))/g, '.');
    }

    function fetchBinanceP2P(tradeType) {
        return new Promise((resolve, reject) => {
            if (typeof GM_xmlhttpRequest !== 'function') {
                reject(new Error('Thiếu GM_xmlhttpRequest'));
                return;
            }
            GM_xmlhttpRequest({
                method: 'POST',
                url: 'https://p2p.binance.com/bapi/c2c/v2/friendly/c2c/adv/search',
                headers: { 'Content-Type': 'application/json' },
                data: JSON.stringify({
                    asset: 'USDT',
                    fiat: 'VND',
                    tradeType,
                    page: 1,
                    rows: 1
                }),
                timeout: 10000,
                onload(res) {
                    try {
                        const json = JSON.parse(res.responseText);
                        const item = json && json.data && json.data[0];
                        if (!item || !item.adv) {
                            reject(new Error('Không có dữ liệu'));
                            return;
                        }
                        resolve({
                            price: formatVndPrice(item.adv.price),
                            nick: (item.advertiser && item.advertiser.nickName ? String(item.advertiser.nickName) : '').trim()
                        });
                    } catch (e) {
                        reject(e);
                    }
                },
                onerror() {
                    reject(new Error('Lỗi kết nối Binance'));
                },
                ontimeout() {
                    reject(new Error('Timeout Binance'));
                }
            });
        });
    }

    function fetchBinanceBtcPrice() {
        return new Promise((resolve) => {
            if (typeof GM_xmlhttpRequest !== 'function') {
                resolve('--');
                return;
            }
            GM_xmlhttpRequest({
                method: 'GET',
                url: 'https://api.binance.com/api/v3/ticker/price?symbol=BTCUSDT',
                timeout: 10000,
                onload(res) {
                    try {
                        const json = JSON.parse(res.responseText);
                        resolve(json && json.price ? `${formatVndPrice(json.price)}$` : '--');
                    } catch (_) {
                        resolve('--');
                    }
                },
                onerror() { resolve('--'); },
                ontimeout() { resolve('--'); }
            });
        });
    }

    function makePriceBox(text, borderColor, textColor) {
        const box = document.createElement('div');
        box.style.cssText = `padding:8px 15px;border-radius:10px;background:transparent;border:1.5px solid ${borderColor};font-size:18px;font-weight:700;color:${textColor};white-space:nowrap;`;
        box.textContent = text;
        return box;
    }

    const GAS_STATE_URL = 'https://script.google.com/macros/s/AKfycby1OwNAVvYVOm0ZWPs4whBGD2Yk1g1g95vF75BYH8_97Vxdx1BaE0Ps8ZBnNuSiVT-Z/exec';

    function fetchBotMessage() {
        return new Promise((resolve) => {
            GM_xmlhttpRequest({
                method: 'GET',
                url: GAS_STATE_URL,
                timeout: 10000,
                onload: (res) => {
                    try {
                        const json = JSON.parse(res.responseText);
                        resolve(json && json.last_message_text ? json.last_message_text : '');
                    } catch {
                        resolve('');
                    }
                },
                onerror: () => resolve(''),
                ontimeout: () => resolve('')
            });
        });
    }

    function extractBotSummary(botText) {
        if (!botText) return '--';
        const lines = botText.split('\n').map((l) => l.trim()).filter(Boolean);
        const parts = [];
        for (const line of lines) {
            const m = line.match(/^(?:App|Win)\s*:\s*([\d,\.]+)\s*-\s*([\d,\.]+)/i);
            if (m) parts.push(`${m[1]}:${m[2]}`);
        }
        return parts.length ? parts.join(' - ') : '--';
    }

    async function updateBinancePrices() {
        const body = document.getElementById('tt-binance-body');
        if (!body) return;
        try {
            const [sellData, buyData, botText] = await Promise.all([
                fetchBinanceP2P('SELL'),
                fetchBinanceP2P('BUY'),
                fetchBotMessage()
            ]);
            const now = new Date().toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit', second: '2-digit' });
            const box = document.createElement('div');
            box.style.cssText = 'padding:4px 10px;border-radius:7px;background:rgba(18,18,18,0.75);border:1px solid rgba(255,255,255,0.2);text-align:center;backdrop-filter:blur(6px);white-space:nowrap;';

            const line1 = document.createElement('div');
            line1.style.cssText = 'font-size:12px;font-weight:700;line-height:1.25;';
            const sellSpan = document.createElement('span');
            sellSpan.style.color = '#0ecb81';
            sellSpan.textContent = sellData.price;
            const sepSpan = document.createElement('span');
            sepSpan.style.color = '#94a3b8';
            sepSpan.textContent = ' - ';
            const buySpan = document.createElement('span');
            buySpan.style.color = '#f6465d';
            buySpan.textContent = buyData.price;
            line1.append(sellSpan, sepSpan, buySpan);

            const line2 = document.createElement('div');
            line2.style.cssText = 'font-size:9px;font-weight:700;color:#F0B90B;margin-top:1px;';
            const timeSpan = document.createElement('span');
            timeSpan.style.color = '#38bdf8';
            timeSpan.textContent = `(${now})`;
            line2.append(`${extractBotSummary(botText)} `, timeSpan);

            box.appendChild(line1);
            box.appendChild(line2);
            body.replaceChildren(box);
        } catch (err) {
            const errEl = document.createElement('div');
            errEl.style.cssText = 'color:#f6465d;font-size:12px;padding:6px;';
            errEl.textContent = `Không lấy được giá Binance P2P (${err.message || err})`;
            body.replaceChildren(errEl);
        }
    }

    function startBinancePolling() {
        if (binancePollingTimer) return;
        updateBinancePrices();
        binancePollingTimer = setInterval(updateBinancePrices, 60000);
    }

    function ensureBinancePanel() {
        if (!document.body || document.getElementById('tt-binance-panel')) return;

        const panel = document.createElement('div');
        panel.id = 'tt-binance-panel';
        panel.style.cssText = [
            'position:relative',
            'width:auto',
            'display:flex',
            'flex-direction:column',
            'background:transparent',
            'border:none',
            'border-radius:12px',
            'color:#fff',
            'overflow:hidden',
            'font-family:system-ui,-apple-system,sans-serif',
            'pointer-events:auto'
        ].join(';');

        const body = document.createElement('div');
        body.id = 'tt-binance-body';
        body.style.cssText = 'padding:0;';
        const loadingEl = document.createElement('div');
        loadingEl.style.cssText = 'color:#aaa;font-size:10px;text-align:center;padding:4px 8px;';
        loadingEl.textContent = 'Đang tải giá...';
        body.appendChild(loadingEl);

        panel.appendChild(body);
        const wrap = document.getElementById('tt-floating-controls');
        if (wrap) {
            wrap.appendChild(panel);
        } else {
            panel.style.position = 'fixed';
            panel.style.top = '8px';
            panel.style.right = '16px';
            panel.style.zIndex = '99999';
            panel.style.transform = 'scale(1.05)';
            panel.style.transformOrigin = 'top right';
            document.body.appendChild(panel);
        }
        startBinancePolling();
    }

    function ensureViewerToggleButton() {
        if (isTikTok && document.body && !document.getElementById('tt-floating-controls')) {
            const wrap = document.createElement('div');
            wrap.id = 'tt-floating-controls';
            wrap.style.cssText = 'position:fixed;top:8px;right:16px;z-index:99999;display:flex;align-items:center;gap:8px;pointer-events:none;transform:scale(1.05);transform-origin:top right;';

            wrap.appendChild(createToggleBtn('tt-livelist-toggle-btn', 'Live LIST', LIVE_LIST_STORAGE_KEY, applyLiveListState));
            wrap.appendChild(createToggleBtn('tt-viewer-toggle-btn', 'Người xem', STORAGE_KEY, applyPublicScreenState, true));
            Array.from(wrap.children).forEach((btn) => { btn.style.pointerEvents = 'auto'; });

            document.body.appendChild(wrap);
            updateFloatingControlsPosition(localStorage.getItem(LIVE_LIST_STORAGE_KEY) === '1');
        }
        ensureBinancePanel();
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', ensureViewerToggleButton);
    } else {
        ensureViewerToggleButton();
    }
    setInterval(ensureViewerToggleButton, 1500);
})();
