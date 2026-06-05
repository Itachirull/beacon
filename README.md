<p align="center">
  <img src="desktop/src/main/resources/icon.png" width="92" alt="Beacon logo">
</p>

<h1 align="center">Beacon</h1>

<p align="center">
  <b>Минималистичный VLESS Reality клиент для Windows, Linux, Android и macOS.</b><br>
  Свой сервер, локальные ключи, без аккаунтов, облака и телеметрии.
</p>

## Что это

Beacon подключает ваш VLESS Reality сервер без сложной настройки: вставьте `vless://` ключ или ссылку подписки, выберите сервер и включите подключение.

## Что добавлено

- настраиваемые правила маршрутизации для:
  - доменов
  - IP/CIDR
  - Android package names
  - desktop process names
- локальные сети по умолчанию исключаются из proxy и идут напрямую
- подготовка общей модели routing-настроек для Android и desktop

## Возможности

- `Proxy` — системный прокси для браузеров и приложений, которые его поддерживают
- `TUN` — весь трафик системы через сервер, включая приложения, которым нужен полный туннель
- `WARP` — отдельный маршрут для Google/Discord и пользовательских правил через Cloudflare WireGuard
- подписки — импорт списка серверов, проверка задержки и выбор профиля
- локальное хранение ключей: DPAPI на Windows, Android Keystore на Android, профиль в пользовательском конфиге на desktop

## Маршрутизация

Можно задавать списки правил для трёх направлений:

- через `VLESS`
- `Direct` (мимо proxy)
- через `WARP`

Поддерживаются:

- домены
- CIDR
- Android package names
- desktop process names

Замечания:

- домены работают как `domain_suffix`
- маршрутизация по приложениям/процессам лучше всего работает в `TUN` режиме
- локальные сети (`127.0.0.0/8`, `10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, `169.254.0.0/16`, `100.64.0.0/10`, `::1/128`, `fc00::/7`, `fe80::/10`) всегда отправляются напрямую

## Платформы

Проект ориентирован на:

- Windows
- Linux
- Android
- macOS

Текущая логика маршрутизации собирается общей core-конфигурацией `sing-box`, а платформенные поля разделены так:

- Android → `package_name`
- desktop → `process_name`

## Сборка

Нужны JDK 17+ для desktop и JDK 21+/Android SDK для Android-сборки в исходном проекте.

Desktop run:

```bat
dev\run-desktop-dev.bat
```

Windows package:

```bat
dev\build-windows.bat 0.4.2
```

Android debug build:

```bat
.\gradlew.bat assembleDebug
```

Linux package:

```bash
dev/package-linux.sh 0.4.2
```

macOS package:

```bash
dev/package-macos.sh 0.4.2
```

## Стек

- Kotlin JVM + Android
- Jetpack Compose
- Swing + FlatLaf
- [sing-box](https://github.com/SagerNet/sing-box)
