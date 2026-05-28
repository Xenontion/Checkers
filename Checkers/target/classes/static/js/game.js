// --- 1. Елементи інтерфейсу та Аудіо ---
const canvas = document.getElementById('checkersCanvas');
const ctx = canvas.getContext('2d');
const statusMsg = document.getElementById('status-message');
const condBox = document.getElementById('special-condition');
const tooltip = document.getElementById('tooltip');

const bgMusic = new Audio('music/bgm.mp3');
bgMusic.loop = true;
bgMusic.volume = 0.4;

// --- 2. Стан гри ---
let board = [];
let lastBoardStr = "";
let selectedCell = null;
let availableMoves = [];
let squareSize = 75;

window.currentUserId = null;
window.gameId = null;
let myPlayerType = 0; // 1 - RED, 3 - BLACK
let isPolling = false;

let currentTheme = { dark: "#16213e", light: "#0f3460" };
let hintsEnabled = true;

const modInfo = {
    "Втомлена дамка": "Дамка втрачає сили: вона не може робити серію стрибків за один хід.",
    "Мирні шашки": "У цій грі бити фігури суперника не обов'язково.",
    "Тил під захистом": "Прості шашки бояться відступати: хід назад суворо заборонено.",
    "Важкі кроки": "Дамка стає важкою: вона може пересуватися лише на одну сусідню клітинку.",
    "Камікадзе": "Після успішного взяття фігури суперника, ваша шашка також зникає.",
    "Обмежений вибір": "Сервер залишає лише один випадковий варіант ходу.",
    "Швидка коронація": "Шашка стає дамкою вже на передостанньому ряду.",
    "Класика": "Звичайна гра без додаткових модифікаторів."
};

// --- 3. Ініціалізація та Адаптивність ---
document.addEventListener("DOMContentLoaded", () => {
    if (!canvas) return;
    applyForceLayout(); // Примусове очищення позиціонування
    resizeCanvas();
    initTooltips();
    refreshLeaderboard();
});

// Метод для повного виправлення "наповзання" елементів на мобільних пристроях
function applyForceLayout() {
    const isMobile = window.innerWidth <= 1100;
    const uiLayer = document.getElementById('ui-layer');
    const sidebar = document.getElementById('sidebar');
    const container = document.getElementById('game-container');

    if (isMobile && uiLayer && sidebar && container) {
        // Примусово скидаємо inline-стилі, що ламають верстку
        [uiLayer, sidebar, container].forEach(el => {
            el.style.setProperty('position', 'static', 'important');
            el.style.setProperty('left', 'auto', 'important');
            el.style.setProperty('top', 'auto', 'important');
            el.style.setProperty('width', '100%', 'important');
        });

        // Гарантуємо правильний порядок: Гра зверху
        container.style.setProperty('order', '-1', 'important');
    }
}

function resizeCanvas() {
    const container = document.getElementById('game-container');
    if (!container) return;

    const padding = 20;
    const availableWidth = container.clientWidth - padding;
    const size = Math.min(availableWidth, 600); // Максимум 600px для десктопа

    canvas.width = size;
    canvas.height = size;

    // Динамічний розрахунок розміру клітинки залежно від поточної розмірності масиву дошки
    if (board && board.length > 0) {
        squareSize = canvas.width / board.length;
    } else {
        squareSize = canvas.width / 8;
    }
    draw();
}

window.addEventListener('resize', () => {
    applyForceLayout();
    resizeCanvas();
});

// --- 4. Мережева логіка (Polling) ---
function startPolling() {
    if (isPolling) return;
    isPolling = true;

    const pollInterval = setInterval(async () => {
        if (!window.gameId) return;

        try {
            const response = await fetch(`/api/game/status/${window.gameId}?t=${Date.now()}`);
            if (response.ok) {
                const data = await response.json();
                const currentStr = JSON.stringify(data.board);

                if (lastBoardStr !== currentStr) {
                    board = data.board;
                    lastBoardStr = currentStr;
                    // Перераховуємо розмір клітинки, оскільки сервер міг повернути дошку 10х10
                    squareSize = canvas.width / board.length;
                    draw();
                }

                if (data.active === false) {
                    clearInterval(pollInterval);
                    isPolling = false;
                    statusMsg.innerHTML = `<b style="color:gold">ГРУ ЗАВЕРШЕНО</b>`;
                    draw();
                    setTimeout(() => {
                        alert("Партія закінчена! Рейтинг оновлено.");
                        if (window.currentUserId) updateUIStatistics(window.currentUserId);
                        refreshLeaderboard();
                    }, 500);
                    return;
                }

                const turnColor = data.currentPlayer === 1 ? "Червоних" : "Чорних";
                if (data.currentPlayer === myPlayerType) {
                    statusMsg.innerHTML = `<b style="color:#00fff2">ВАШ ХІД (${turnColor})</b>`;
                } else {
                    statusMsg.innerHTML = `Очікування суперника (${turnColor})...`;
                }
            }
        } catch (e) { console.error("Polling error:", e); }
    }, 1000);
}

// --- 5. Обробка кліків (з динамічним масштабуванням 8х8 та 10х10) ---
canvas.addEventListener('click', async (e) => {
    if (!window.gameId || !board.length) return;

    const rect = canvas.getBoundingClientRect();
    const scaleX = canvas.width / rect.width; // Коефіцієнт масштабування для респонсиву
    const scaleY = canvas.height / rect.height;

    // Розрахунок поточної клітинки базується суворо на фактичній довжині масиву (8 або 10)
    const currentBoardSize = board.length;
    const c = Math.floor(((e.clientX - rect.left) * scaleX) / (canvas.width / currentBoardSize));
    const r = Math.floor(((e.clientY - rect.top) * scaleY) / (canvas.height / currentBoardSize));

    // Валідація виходу за межі масиву (про всяк випадок при швидких кліках на мобільних)
    if (r < 0 || r >= currentBoardSize || c < 0 || c >= currentBoardSize) return;

    if (selectedCell && selectedCell.r === r && selectedCell.c === c) {
        selectedCell = null; availableMoves = []; draw(); return;
    }

    if (!selectedCell) {
        const piece = board[r][c];
        const isMyPiece = (myPlayerType === 1 && (piece === 1 || piece === 2)) ||
            (myPlayerType === 3 && (piece === 3 || piece === 4));

        if (isMyPiece) {
            selectedCell = { r, c };
            try {
                const response = await fetch(`/api/game/moves?gameId=${window.gameId}&row=${r}&col=${c}&t=${Date.now()}`);
                if (response.ok) availableMoves = await response.json();
            } catch (err) { console.error(err); }
            draw();
        }
    } else {
        const move = { fromRow: selectedCell.r, fromCol: selectedCell.c, toRow: r, toCol: c };

        if (!availableMoves.some(m => m.toRow === r && m.toCol === c)) {
            selectedCell = null; availableMoves = []; draw(); return;
        }

        try {
            const response = await fetch(`/api/game/move/${window.gameId}`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(move)
            });

            if (response.ok) {
                const data = await response.json();
                board = data.board;
                lastBoardStr = JSON.stringify(board);
                availableMoves = [];
                selectedCell = null;

                if (data.status === "CONTINUE_JUMP") {
                    selectedCell = { r: move.toRow, c: move.toCol };
                    statusMsg.innerText = "Бийте далі!";
                    const jumpRes = await fetch(`/api/game/moves?gameId=${window.gameId}&row=${r}&col=${c}&t=${Date.now()}`);
                    if (jumpRes.ok) availableMoves = await jumpRes.json();
                }
                draw();
            } else {
                statusMsg.innerText = await response.text();
                selectedCell = null; availableMoves = []; draw();
            }
        } catch (err) { console.error(err); }
    }
});

// --- 6. Візуалізація (Rendering) ---
function draw() {
    if (!board || board.length === 0) return;
    const size = board.length;
    squareSize = canvas.width / size; // Динамічне перевизначення кроку сітки (для 8х8 це 1/8, для 10х10 це 1/10)
    ctx.clearRect(0, 0, canvas.width, canvas.height);

    for (let r = 0; r < size; r++) {
        for (let c = 0; c < size; c++) {
            // Малювання клітинок
            ctx.fillStyle = (r % 2 === c % 2) ? currentTheme.light : currentTheme.dark;
            ctx.fillRect(c * squareSize, r * squareSize, squareSize, squareSize);

            // Підказки ходів
            if (hintsEnabled && availableMoves.some(m => m.toRow === r && m.toCol === c)) {
                ctx.beginPath();
                ctx.arc(c * squareSize + squareSize / 2, r * squareSize + squareSize / 2, squareSize * 0.15, 0, Math.PI * 2);
                ctx.fillStyle = "rgba(0, 255, 242, 0.5)";
                ctx.fill();
            }

            // Виділена клітинка
            if (selectedCell && selectedCell.r === r && selectedCell.c === c) {
                ctx.strokeStyle = "#00fff2";
                ctx.lineWidth = Math.max(2, squareSize * 0.05);
                ctx.strokeRect(c * squareSize + 2, r * squareSize + 2, squareSize - 4, squareSize - 4);
            }

            // Малювання фігур
            const p = board[r][c];
            if (p > 0) {
                const cx = c * squareSize + squareSize / 2;
                const cy = r * squareSize + squareSize / 2;
                ctx.beginPath();
                ctx.arc(cx, cy, squareSize * 0.38, 0, Math.PI * 2);
                ctx.fillStyle = (p <= 2) ? "#e74c3c" : "#222";
                ctx.fill();
                ctx.strokeStyle = "white";
                ctx.lineWidth = Math.max(1, squareSize * 0.03);
                ctx.stroke();

                if (p === 2 || p === 4) { // Дамки
                    ctx.fillStyle = "gold";
                    ctx.font = `bold ${Math.floor(squareSize * 0.4)}px Arial`;
                    ctx.textAlign = "center";
                    ctx.fillText("K", cx, cy + (squareSize * 0.12));
                }
            }
        }
    }
}

// --- 7. Керування профілем та Статистика ---
window.handleRegister = async function() {
    const user = document.getElementById('reg-username').value;
    const pass = document.getElementById('reg-password').value;
    const msgArea = document.getElementById('reg-message');

    if (!user || !pass) {
        if(msgArea) msgArea.innerText = "Заповніть усі поля!";
        return;
    }

    const formData = new FormData();
    formData.append('username', user);
    formData.append('password', pass);

    try {
        if(msgArea) msgArea.innerText = "Обробка...";
        const response = await fetch('/api/auth/register', { method: 'POST', body: formData });

        if (response.ok) {
            const userRes = await fetch(`/api/users/search?name=${user}&t=${Date.now()}`);
            const userData = await userRes.json();

            window.currentUserId = userData.id;
            updateUIStatistics(userData.id);
            refreshLeaderboard();

            document.getElementById('auth-section').style.display = "none";
            if(msgArea) msgArea.innerText = "Успішно!";
        } else {
            if(msgArea) msgArea.innerText = "Помилка (вже існує?)";
        }
    } catch (e) {
        console.error(e);
        if(msgArea) msgArea.innerText = "Сервер недоступний";
    }
};

async function updateUIStatistics(userId) {
    if (!userId) return;
    try {
        const response = await fetch(`/api/users/${userId}?t=${Date.now()}`);
        const user = await response.json();
        document.getElementById('player-name').innerText = user.username;
        document.getElementById('player-wins').innerText = user.wins;
        document.getElementById('player-losses').innerText = user.losses;
        document.getElementById('player-rating').innerText = user.rating + " ELO";
    } catch (e) {}
}

async function refreshLeaderboard() {
    try {
        const response = await fetch('/api/users/leaderboard?t=' + Date.now());
        if (!response.ok) return;
        const topPlayers = await response.json();
        const tbody = document.getElementById('leaderboard-body');
        if (!tbody) return;

        tbody.innerHTML = "";
        topPlayers.forEach((user, index) => {
            const isMe = user.id === window.currentUserId;
            const avatar = user.avatarPath || `https://ui-avatars.com/api/?name=${user.username}&background=random`;
            tbody.innerHTML += `
                <tr style="${isMe ? 'background: rgba(0,255,242,0.1); color: #00fff2; font-weight: bold;' : ''}">
                    <td style="padding: 5px;">${index + 1}</td>
                    <td>
                        <img src="${avatar}" class="mini-avatar" style="width:20px; height:20px; border-radius:50%; vertical-align:middle; margin-right:5px;">
                        ${user.username}
                    </td>
                    <td style="text-align:right; padding-right:5px;">${user.rating}</td>
                </tr>`;
        });
    } catch (e) { console.error("Leaderboard error:", e); }
}

// --- 8. Керування іграми ---
window.startNewGame = async function() {
    if (!window.currentUserId) { alert("Увійдіть в систему!"); return; }
    const rules = document.getElementById('rule-select').value;

    try {
        const response = await fetch(`/api/game/new?rules=${rules}&redId=${window.currentUserId}`, { method: 'POST' });
        const data = await response.json();

        window.gameId = data.gameId;
        myPlayerType = 1;
        board = data.board;
        lastBoardStr = JSON.stringify(board);

        document.getElementById('player-color-dot').style.background = "#e74c3c";
        condBox.innerText = "Умова: " + data.modifier;
        condBox.style.display = 'block';

        // Перераховуємо розмір під отриману від сервера дошку (наприклад, 10 для International)
        squareSize = canvas.width / board.length;

        startPolling();
        draw();
    } catch (e) { alert("Помилка створення гри"); }
};

window.joinGame = async function() {
    if (!window.currentUserId) { alert("Увійдіть в систему!"); return; }

    try {
        const response = await fetch(`/api/game/join?blackId=${window.currentUserId}`, { method: 'POST' });
        if (response.ok) {
            const data = await response.json();
            window.gameId = data.gameId;
            myPlayerType = 3;

            document.getElementById('player-color-dot').style.background = "#222";

            const statusRes = await fetch(`/api/game/status/${window.gameId}?t=${Date.now()}`);
            const statusData = await statusRes.json();
            board = statusData.board;
            lastBoardStr = JSON.stringify(board);
            condBox.innerText = "Умова: " + statusData.modifier;
            condBox.style.display = 'block';

            // Перераховуємо розмір під отриману від сервера дошку
            squareSize = canvas.width / board.length;

            startPolling();
            draw();
        } else {
            alert(await response.text());
        }
    } catch (e) { alert("Немає доступних ігор"); }
};

// --- 9. Налаштування та Інтерфейс ---
function changeTheme() {
    const theme = document.getElementById('theme-select').value;
    switch(theme) {
        case 'cyber': currentTheme = { dark: "#16213e", light: "#0f3460" }; break;
        case 'wood': currentTheme = { dark: "#5d4037", light: "#d7ccc8" }; break;
        default: currentTheme = { dark: "#7f8c8d", light: "#ecf0f1" };
    }
    draw();
}

window.updateFavoriteTheme = async function(themeValue) {
    changeTheme();
    if (window.currentUserId) {
        try {
            await fetch(`/api/users/${window.currentUserId}/theme?theme=${themeValue}`, { method: 'POST' });
        } catch (e) {}
    }
};

window.toggleMusic = function() {
    const musicBtn = document.getElementById('music-toggle');
    if (bgMusic.paused) {
        bgMusic.play().catch(()=>{});
        musicBtn.innerText = "ВКЛ";
        musicBtn.style.background = "#2ecc71";
    } else {
        bgMusic.pause();
        musicBtn.innerText = "ВИКЛ";
        musicBtn.style.background = "#e74c3c";
    }
};

window.toggleHints = function() {
    hintsEnabled = document.getElementById('show-hints').checked;
    if (!hintsEnabled) availableMoves = [];
    draw();
};

function initTooltips() {
    if (!condBox) return;
    condBox.addEventListener('mouseenter', (e) => {
        const currentMod = condBox.innerText.replace("Умова: ", "");
        if (modInfo[currentMod]) {
            tooltip.innerText = modInfo[currentMod];
            tooltip.style.display = 'block';
        }
    });
    condBox.addEventListener('mousemove', (e) => {
        tooltip.style.left = (e.pageX + 15) + 'px';
        tooltip.style.top = (e.pageY + 15) + 'px';
    });
    condBox.addEventListener('mouseleave', () => tooltip.style.display = 'none');
}