<div align="center">

<img src="docs/banner.svg" alt="ArhipLab // Diary" width="100%" />

<br/><br/>

[![Release](https://img.shields.io/github/v/release/ArhipLab/arhiplab-diary?style=for-the-badge&color=D71921&labelColor=0E0E10)](https://github.com/ArhipLab/arhiplab-diary/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/ArhipLab/arhiplab-diary/total?style=for-the-badge&color=FFFFFF&labelColor=0E0E10)](https://github.com/ArhipLab/arhiplab-diary/releases)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-0E0E10?style=for-the-badge&logo=android&logoColor=FFFFFF)](https://github.com/ArhipLab/arhiplab-diary)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose-0E0E10?style=for-the-badge&logo=kotlin&logoColor=FFFFFF)](https://kotlinlang.org/)
[![License](https://img.shields.io/github/license/ArhipLab/arhiplab-diary?style=for-the-badge&color=18181B&labelColor=0E0E10)](LICENSE)

<br/>

**[Скачать готовый APK (v2.8.0)](https://github.com/ArhipLab/arhiplab-diary/releases/latest)**

</div>

---

> [!IMPORTANT]
> На данный момент приложение работает **только для Московской области** (`authedu.mosreg.ru`, регион `/50/`). Другие регионы и московский МЭШ (`school.mos.ru`) не поддерживаются.

Минималистичный, быстрый и оффлайн-независимый Android-клиент для школьного портала **«Моя школа» (Мособласть)** в эстетике **Nothing OS** — без тормозов браузера и лишнего визуального мусора.

---

## Возможности

| Раздел | Что умеет |
| :--- | :--- |
| **Вход (ЕСИА)** | Авторизация через **Госуслуги** внутри защищённого HTTPS `WebView` с автоматическим захватом сессии и определением класса из `/profile`. |
| **Стена** | Локальные заметки, закрепление важных постов (`Pin`) долгим нажатием и быстрое добавление. |
| **ДЗ** | Навигация по дням и неделям с плавными слайдами, отметка выполнения, карточка задания с материалами и тестами. |
| **Уроки** | Расписание по неделям, детали урока (учитель, тема, кабинет, оценки, материалы) и **живой таймер до звонка** в шапке. |
| **Оценки** | Лента по дням/неделям, 1–3 триместры, dot-matrix график и **калькулятор оценок** с проверкой порога округления (`4.51+`). |
| **Виджет и пуши** | Виджет на рабочий стол (`NothingDiaryWidgetProvider`) + фоновая проверка новых оценок и ДЗ каждые **30 минут** (`WorkManager`). |
| **Темы (⚙)** | Плавное переключение **Тёмная (AMOLED)** / **Светлая (Nothing)** / **Системная** с сохранением выбора. |

---

## Безопасность

- **Только HTTPS:** cleartext-трафик полностью запрещён (`usesCleartextTraffic="false"`, `cleartextTrafficPermitted="false"`, `MIXED_CONTENT_NEVER_ALLOW`).
- **Изоляция токенов:** `Cookie`, `Authorization: Bearer`, `Auth-Token` и `Profile-Id` подставляются в `AuthInterceptor` **только** для доверенных HTTPS-хостов `*.mosreg.ru`.
- **Локальное шифрование:** токены и куки хранятся в `EncryptedSharedPreferences` (`AES256_SIV` + `AES256_GCM`) с ключом в аппаратном **Android Keystore**.
- **Приватность:** `allowBackup="false"`, `PendingIntent.FLAG_IMMUTABLE`, уведомления с `VISIBILITY_PRIVATE`, отключение HTTP-логирования (`Level.NONE`) в релизе.
- **Полный выход:** удаляет локальную базу Room, `EncryptedSharedPreferences`, логи, активные уведомления, виджет и системную сессию `WebView` (`CookieManager` + `WebStorage`).

---

## Стек

- **Язык и UI:** Kotlin, Jetpack Compose, Material 3, AnimatedContent
- **Архитектура:** Offline-First (`Repository` + `StateFlow` + `ViewModel`)
- **База данных:** Room (`SQLite`)
- **Сеть:** Retrofit 2, OkHttp 4, Gson
- **Фон и безопасность:** WorkManager, AndroidX Security Crypto (`EncryptedSharedPreferences`)

---

## Сборка из исходников

Требуется Android SDK (API 35) и JDK 17 или JDK 21:

```bash
git clone https://github.com/ArhipLab/arhiplab-diary.git
cd arhiplab-diary
./gradlew assembleDebug
```

Для подписанной `release`-сборки с R8-минификацией создайте файл `keystore.properties` в корне проекта (он уже добавлен в `.gitignore`):

```properties
storeFile=/path/to/your-release-key.jks
storePassword=...
keyAlias=...
keyPassword=...
```

```bash
./gradlew assembleRelease
```

---

## Лицензия

Проект распространяется под лицензией **MIT** — подробнее в [LICENSE](LICENSE).
