document.addEventListener('DOMContentLoaded', function () {
    const chatWin = document.getElementById('chatWindow');
    const openBtn = document.getElementById('openChat');
    const closeBtn = document.getElementById('closeChat');
    const chatForm = document.getElementById('chatForm');
    const chatInput = document.getElementById('chatInput');
    const chatMsgs = document.getElementById('chatMessages');

    // --- 1. ВОССТАНОВЛЕНИЕ ПАМЯТИ ПРИ ЗАГРУЗКЕ СТРАНИЦЫ ---
    if (sessionStorage.getItem('chatHistory')) {
        chatMsgs.innerHTML = sessionStorage.getItem('chatHistory');
        chatMsgs.scrollTop = chatMsgs.scrollHeight;
    }
    
    // Если чат был открыт до перехода на другую страницу - оставляем его открытым
    if (sessionStorage.getItem('chatOpen') === 'true' && chatWin) {
        chatWin.style.display = 'flex';
    }

    // --- ФУНКЦИЯ СОХРАНЕНИЯ СОСТОЯНИЯ ---
    function saveChatState() {
        sessionStorage.setItem('chatHistory', chatMsgs.innerHTML);
    }

    // --- 2. ЛОГИКА ОТКРЫТИЯ / ЗАКРЫТИЯ ---
    if (openBtn) {
        openBtn.onclick = () => {
            chatWin.style.display = 'flex';
            chatWin.classList.add('animate__animated', 'animate__fadeInUp');
            sessionStorage.setItem('chatOpen', 'true'); // Запоминаем, что чат открыт
            
            // Если чат девственно чист - запускаем стартовое приветствие
            if (chatMsgs.innerHTML.trim() === '') {
                processAI('привет'); 
            }
        };
    }

    if (closeBtn) {
        closeBtn.onclick = () => {
            chatWin.style.display = 'none';
            sessionStorage.setItem('chatOpen', 'false'); // Запоминаем, что чат закрыт
        };
    }

    // --- 3. ДОБАВЛЕНИЕ СООБЩЕНИЙ ---
    window.addMessage = function(text, side) {
        const div = document.createElement('div');
        div.className = `msg msg-${side}`;
        div.innerHTML = text;
        chatMsgs.appendChild(div);
        chatMsgs.scrollTop = chatMsgs.scrollHeight;
        saveChatState(); // Сохраняем историю после каждого чиха
    };

    window.sendOption = function(text) {
        addMessage(text, 'user');
        
        // Визуально "гасим" старые кнопки и отключаем их, чтобы не нажимали дважды
        const oldOptions = document.querySelectorAll('.chat-options');
        oldOptions.forEach(opt => {
            opt.style.opacity = '0.5';
            opt.style.pointerEvents = 'none'; 
        });
        
        saveChatState();
        processAI(text);
    };

    if (chatForm) {
        chatForm.onsubmit = (e) => {
            e.preventDefault();
            const text = chatInput.value.trim();
            if (!text) return;
            
            addMessage(text, 'user');
            chatInput.value = '';
            processAI(text);
        };
    }

    // --- 4. ОБЩЕНИЕ С СЕРВЕРОМ ---
    function processAI(query) {
        const loadingDiv = document.createElement('div');
        loadingDiv.className = 'msg msg-bot';
        loadingDiv.innerHTML = '<span class="spinner-dots">●●●</span>';
        chatMsgs.appendChild(loadingDiv);
        chatMsgs.scrollTop = chatMsgs.scrollHeight;
        saveChatState();

        setTimeout(() => {
            fetch('ai_helper.php', {
                method: 'POST',
                headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
                body: 'query=' + encodeURIComponent(query)
            })
            .then(res => res.json())
            .then(data => {
                if (loadingDiv.parentNode) {
                    chatMsgs.removeChild(loadingDiv);
                }
                addMessage(data.answer, 'bot');

                // Генерация новых кнопок
                if (data.options && data.options.length > 0) {
                    const optDiv = document.createElement('div');
                    optDiv.className = 'chat-options';
                    data.options.forEach(opt => {
                        const btn = document.createElement('button');
                        btn.className = 'opt-btn';
                        btn.innerText = opt.label;
                        
                        // ВАЖНО: Записываем событие прямо в HTML-атрибут, чтобы оно пережило перезагрузку страницы!
                        btn.setAttribute('onclick', `sendOption('${opt.label}')`);
                        
                        optDiv.appendChild(btn);
                    });
                    chatMsgs.appendChild(optDiv);
                }
                chatMsgs.scrollTop = chatMsgs.scrollHeight;
                saveChatState(); // Финальное сохранение истории с ответом и кнопками
            })
            .catch(err => {
                console.error('AI Error:', err);
                if (loadingDiv.parentNode) chatMsgs.removeChild(loadingDiv);
                addMessage('Извините, возникла ошибка связи. Попробуйте еще раз позже.', 'bot');
            });
        }, 800);
    }
});
document.addEventListener('DOMContentLoaded', () => {
    // Настройки: когда элемент на 15% виден в окне, запускаем анимацию
    const observerOptions = {
        threshold: 0.15
    };

    const observer = new IntersectionObserver((entries) => {
        entries.forEach(entry => {
            if (entry.isIntersecting) {
                // Добавляем класс active, который запускает CSS-переход
                entry.target.classList.add('active');
                // После появления перестаем следить за элементом (для производительности)
                observer.unobserve(entry.target);
            }
        });
    }, observerOptions);

    // Ищем все элементы с классом reveal и запускаем за ними слежку
    const revealElements = document.querySelectorAll('.reveal');
    revealElements.forEach(el => observer.observe(el));
});