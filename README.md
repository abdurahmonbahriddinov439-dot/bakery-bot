# 🍞 Bakery Bot — Deploy Qo'llanmasi

## Loyiha strukturasi
```
src/main/java/com/bakery/bot/
├── BakeryBotApplication.java
├── bot/
│   └── BakeryBot.java               ← Long Polling bot
├── config/
│   ├── AbsSenderConfig.java
│   ├── BotConfig.java
│   └── BotInitializer.java
├── dto/
│   ├── CartItemDto.java
│   └── UserSession.java
├── entity/
│   ├── Bread.java
│   ├── Order.java
│   ├── OrderItem.java
│   ├── OrderStatus.java
│   ├── Role.java
│   └── User.java
├── handler/
│   ├── AdminHandler.java
│   ├── ClientHandler.java
│   └── UpdateRouter.java
├── repository/
│   ├── BreadRepository.java
│   ├── OrderRepository.java
│   └── UserRepository.java
├── service/
│   ├── BreadService.java
│   ├── MessageSender.java
│   ├── OrderService.java
│   ├── SessionService.java
│   └── UserService.java
└── util/
    ├── Keyboards.java
    └── Messages.java
```

---

## 1. Local (IntelliJ) da ishga tushirish

1. PostgreSQL o'rnating va `bakery_bot` database yarating:
```sql
CREATE DATABASE bakery_bot;
```

2. `schema.sql` ni pgAdmin da ishga tushiring

3. `application.properties` ni to'ldiring:
```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/bakery_bot
spring.datasource.username=postgres
spring.datasource.password=PAROLINGIZ
telegram.bot.token=BOT_TOKENINGIZ
telegram.bot.username=BOT_USERNAME
telegram.admin.chat-id=SIZNING_TELEGRAM_ID
```

4. IntelliJ da Run tugmasini bosing ✅

---

## 2. VPS da deploy qilish

### 2.1 — JAR fayl yaratish
IntelliJ **Terminal** da:
```bash
mvn clean package -DskipTests
```
`target/bakery-bot-1.0.0.jar` fayl yaratiladi.

### 2.2 — VPS ga ko'chirish
```bash
scp target/bakery-bot-1.0.0.jar user@YOUR_VPS_IP:/home/user/bakery/
```

### 2.3 — VPS da PostgreSQL sozlash
```bash
sudo apt install postgresql -y
sudo -u postgres psql
CREATE DATABASE bakery_bot;
CREATE USER bakery WITH PASSWORD 'parol123';
GRANT ALL PRIVILEGES ON DATABASE bakery_bot TO bakery;
\q
```

### 2.4 — application.properties yuborish
```bash
scp src/main/resources/application.properties user@YOUR_VPS_IP:/home/user/bakery/
```

### 2.5 — Bot ishga tushirish (systemd service)

VPS da `/etc/systemd/system/bakery-bot.service` fayl yarating:
```ini
[Unit]
Description=Bakery Telegram Bot
After=network.target postgresql.service

[Service]
User=user
WorkingDirectory=/home/user/bakery
ExecStart=/usr/bin/java -jar /home/user/bakery/bakery-bot-1.0.0.jar \
  --spring.config.location=/home/user/bakery/application.properties
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload
sudo systemctl enable bakery-bot
sudo systemctl start bakery-bot
sudo systemctl status bakery-bot
```

### 2.6 — Loglarni ko'rish
```bash
sudo journalctl -u bakery-bot -f
```

---

## 3. 409 Conflict xatosini hal qilish

Bu xato bot 2 ta joyda ishlayotgan degani.

**VPS da faqat bitta instance bo'lishiga ishonch hosil qiling:**
```bash
# Barcha java proceslarni ko'rish
ps aux | grep java

# Keraksiz processni to'xtatish
kill -9 PROCESS_ID

# Yoki service orqali
sudo systemctl restart bakery-bot
```

---

## 4. Bot funksiyalari

### Client:
- `/start` — Ro'yxatdan o'tish va bosh menyu
- `🍞 Buyurtma berish` — Non tanlash → miqdor → savat → tasdiqlash
- `📦 Buyurtmalarim` — Barcha buyurtmalar tarixi
- `⭐ Tez buyurtma` — Oxirgi buyurtmani qayta yuborish
- `📞 Aloqa` — Kontakt ma'lumotlari

### Admin:
- `📋 Yangi buyurtmalar` — Kutilayotgan buyurtmalar + real lokatsiya
- `📊 Statistika` — Bugungi sotuvlar
- `🍞 Nonlarni boshqarish` — Qo'shish / narx o'zgartirish / o'chirish

### Muhim:
- Telefon va lokatsiya **faqat bir marta** so'raladi, keyin saqlanadi
- Admin buyurtmaga **Accept/Cancel** bosganda mijozga notification keladi
- Admin lokatsiyani **haqiqiy Telegram location pin** ko'rinishida oladi
- Non qo'shganda: nom → tavsif → narx → rasm (yoki /skip)
