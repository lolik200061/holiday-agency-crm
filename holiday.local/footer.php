<footer style="background: var(--dark); color: white; padding: 50px 0 20px; margin-top: 60px;">
        <div class="container">
        <div class="row mb-4">
            <div class="col-md-4 mb-4">
                <a href="index.php" style="display: inline-block; margin-bottom: 20px;">
                    <img src="img/logotype.png" alt="HoliDay Logo" style="height: 50px; width: auto; filter: brightness(0) invert(1); opacity: 0.9;">
                </a>
                <p style="color: #95a5a6; padding-right: 20px;">
                    Профессиональная организация детских и взрослых праздников. Мы создаем эмоции, которые остаются в памяти навсегда!
                </p>
            </div>
            
            <div class="col-md-4 mb-4">
                <h5 style="margin-bottom: 20px; font-weight: bold;">Навигация</h5>
                <ul style="list-style: none; padding: 0; line-height: 2;">
                    <li><a href="index.php#about" style="color: #ecf0f1; text-decoration: none; transition: 0.3s;">О компании</a></li>
                    <li><a href="catalog.php" style="color: #ecf0f1; text-decoration: none; transition: 0.3s;">Каталог программ</a></li>
                    <li><a href="cart.php" style="color: #ecf0f1; text-decoration: none; transition: 0.3s;">Корзина</a></li>
                    <li><a href="index.php#contacts" style="color: #ecf0f1; text-decoration: none; transition: 0.3s;">Оставить отзыв</a></li>
                </ul>
            </div>
            
            <div class="col-md-4 mb-4">
                <h5 style="margin-bottom: 20px; font-weight: bold;">Контакты</h5>
                <p style="color: #ecf0f1; margin-bottom: 10px;"><i class="fas fa-phone me-2" style="color: var(--primary);"></i> +7 (999) 123-45-67</p>
                <p style="color: #ecf0f1; margin-bottom: 10px;"><i class="fas fa-envelope me-2" style="color: var(--primary);"></i> info@holiday.ru</p>
                <p style="color: #ecf0f1;"><i class="fas fa-map-marker-alt me-2" style="color: var(--primary);"></i> г. Н. Новгород, ул. Праздничная, 15</p>
            </div>
        </div>
        
        <div style="border-top: 1px solid rgba(255,255,255,0.1); padding-top: 20px; text-align: center; color: #95a5a6; font-size: 14px;">
            © <?= date('Y') ?> Агентство праздников «HoliDay». Все права защищены.
        </div>
    </div>
</footer>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>

<script>
document.addEventListener('DOMContentLoaded', function() {
    const navLinks = document.querySelectorAll('a[href^="index.php#"]');
    navLinks.forEach(link => {
        link.addEventListener('click', function(e) {
            if (window.location.pathname.endsWith('index.php') || window.location.pathname === '/') {
                e.preventDefault();
                const targetId = this.getAttribute('href').split('#')[1];
                const targetElement = document.getElementById(targetId);
                if (targetElement) {
                    targetElement.scrollIntoView({ behavior: 'smooth', block: 'start' });
                }
            }
        });
    });
});
</script>
<div class="chat-widget">
    <div class="chat-btn" id="openChat">
        <i class="fas fa-comment-dots"></i>
    </div>

    <div class="chat-window" id="chatWindow">
        <div class="chat-header">
            <span class="fw-bold"><i class="fas fa-robot me-2"></i> HoliHelper</span>
            <button class="btn-close btn-close-white" id="closeChat"></button>
        </div>
        
    <div class="chat-messages" id="chatMessages">
    <div class="msg msg-bot">
        Привет! 😊 Я помогу подобрать идеальную программу для вашего праздника. 
        Для начала, выберите возрастную категорию:
    </div>
    <div class="chat-options" id="chatOptions">
        <button class="opt-btn" onclick="sendOption('0+')">0+</button>
        <button class="opt-btn" onclick="sendOption('6+')">6+</button>
        <button class="opt-btn" onclick="sendOption('10+')">10+</button>
        <button class="opt-btn" onclick="sendOption('12+')">12+</button>
        <button class="opt-btn" onclick="sendOption('16+')">16+</button>
        <button class="opt-btn" onclick="sendOption('18+')">18+</button>
    </div>
</div>

        <div class="chat-footer">
            <form id="chatForm" class="chat-input-group">
                <input type="text" class="chat-input" id="chatInput" placeholder="Или напишите запрос..." autocomplete="off">
                <button type="submit" class="chat-send">
                    <i class="fas fa-paper-plane"></i>
                </button>
            </form>
        </div>
    </div>
</div>

<script src="js/assistant.js?v=<?= time() ?>"></script>
</body>
</html>