// Елементи інтерфейсу
const canvas = document.getElementById('checkersCanvas');
const ctx = canvas.getContext('2d');
const statusMsg = document.getElementById('status-message');
const condBox = document.getElementById('special-condition');

// НАЛАШТУВАННЯ МУЗИКИ
const bgMusic = new Audio('music/bgm.mp3'); // Шлях до твого файлу зі Suno
bgMusic.loop = true;   // Зациклення
bgMusic.volume = 0.4;  // Гучність (від 0 до 1)

let board = [];
let selectedCell = null;
let squareSize = 75;

// 1. Ініціалізація
document.addEventListener("DOMContentLoaded", () => {
    if (!canvas) return;
    canvas.width = 600;
    canvas.height = 600;
    refreshBoard();
});

// Функція для запуску музики (викликається при першій дії)
function playMusic() {
    if (bgMusic.paused) {
        bgMusic.play().catch(e => console.log("Музика чекає на клік користувача"));
    }
}

async function refreshBoard() {
    try {
        const response = await fetch('/api/game/board');
        board = await response.json();
        draw();
    } catch (e) { console.error(e); }
}

// 2. Нова гра
async function startNewGame() {
    playMusic(); // Запускаємо музику при старті гри
    const rules = document.getElementById('rule-select').value;
    try {
        const response = await fetch(`/api/game/new?rules=${rules}`, { method: 'POST' });
        const data = await response.json();
        board = data.board;
        if (condBox) {
            condBox.innerText = "Умова: " + data.modifier;
            condBox.style.display = 'block';
        }
        statusMsg.innerText = "Хід Червоних";
        selectedCell = null;
        draw();
    } catch (e) { alert("Помилка старту"); }
}

// 3. Малювання
function draw() {
    if (!board || board.length === 0) return;
    const size = board.length;
    squareSize = canvas.width / size;
    ctx.clearRect(0, 0, 600, 600);

    for (let r = 0; r < size; r++) {
        for (let c = 0; c < size; c++) {
            ctx.fillStyle = (r % 2 === c % 2) ? "#ecf0f1" : "#7f8c8d";
            ctx.fillRect(c * squareSize, r * squareSize, squareSize, squareSize);

            if (selectedCell && selectedCell.r === r && selectedCell.c === c) {
                ctx.strokeStyle = "#00fff2";
                ctx.lineWidth = 4;
                ctx.strokeRect(c * squareSize + 2, r * squareSize + 2, squareSize - 4, squareSize - 4);
            }

            const p = board[r][c];
            if (p > 0) {
                const cx = c * squareSize + squareSize / 2;
                const cy = r * squareSize + squareSize / 2;
                ctx.beginPath();
                ctx.arc(cx, cy, squareSize * 0.38, 0, Math.PI * 2);
                ctx.fillStyle = (p <= 2) ? "#e74c3c" : "#222";
                ctx.fill();
                ctx.strokeStyle = "white";
                ctx.lineWidth = 2;
                ctx.stroke();
                if (p === 2 || p === 4) {
                    ctx.fillStyle = "gold";
                    ctx.font = "bold 24px Arial";
                    ctx.textAlign = "center";
                    ctx.fillText("K", cx, cy + 8);
                }
            }
        }
    }
}

// 4. Кліки та Ходи
canvas.addEventListener('click', async (e) => {
    playMusic(); // Запасний варіант запуску музики
    const rect = canvas.getBoundingClientRect();
    const c = Math.floor((e.clientX - rect.left) / (rect.width / board.length));
    const r = Math.floor((e.clientY - rect.top) / (rect.height / board.length));

    if (selectedCell && selectedCell.r === r && selectedCell.c === c) {
        selectedCell = null; draw(); return;
    }

    if (!selectedCell) {
        if (board[r][c] !== 0) { selectedCell = { r, c }; draw(); }
    } else {
        const move = { fromRow: selectedCell.r, fromCol: selectedCell.c, toRow: r, toCol: c };
        try {
            const response = await fetch('/api/game/move', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(move)
            });

            if (response.ok) {
                const data = await response.json();
                board = data.board;
                if (data.status.startsWith("WINNER")) {
                    alert("Гру завершено! Переміг: " + data.status.split("_")[1]);
                    location.reload();
                } else {
                    statusMsg.innerText = statusMsg.innerText.includes("Червоних") ? "Хід Чорних" : "Хід Червоних";
                }
            } else {
                const err = await response.text();
                alert(err);
            }
        } catch (err) { console.error(err); }
        selectedCell = null;
        draw();
    }
});

// Реєстрація (без змін)
async function handleRegister() {
    const user = document.getElementById('reg-username').value;
    const pass = document.getElementById('reg-password').value;
    const msg = document.getElementById('reg-message');
    const formData = new FormData();
    formData.append('username', user);
    formData.append('password', pass);
    try {
        const response = await fetch('/api/auth/register', { method: 'POST', body: formData });
        msg.innerText = await response.text();
        if (response.ok) document.getElementById('user-info').innerText = "Користувач: " + user;
    } catch (e) { msg.innerText = "Сервер офлайн"; }
}