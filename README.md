# ATLAS WIKI — информационная система знаний

Проект состоит из трёх клиентов и общего Django API:
- `web_jango` — веб-портал, REST API и Django Admin;
- `desktop_csharp/WikiAdmin` — Windows Forms приложение модератора на .NET 8;
- `mobile_android` — Android-клиент на Kotlin.

## Веб-портал (Windows)
1. Установите Python 3.10–3.12.
2. Откройте PowerShell в `web_jango`.
3. Выполните:

```powershell
py -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
py manage.py migrate
py manage.py runserver 0.0.0.0:8000
```

4. Откройте `http://127.0.0.1:8000/`.
5. Откройте `http://127.0.0.1:8000/`. Восстановленная локальная учётная запись администратора указана в `ADMIN_ACCESS.txt`.

Если в поставляемой базе уже есть учётная запись `admin`, пароль можно безопасно заменить командой:

```powershell
py manage.py changepassword admin
```

Не используйте демонстрационный пароль в интернете. Перед публикацией задайте новый `SECRET_KEY`, `DEBUG=False`, ограничьте `ALLOWED_HOSTS`, включите HTTPS и настройте CORS только на доверенные домены.

## Desktop C#
Откройте `desktop_csharp/WikiAdmin/WikiAdmin.sln` в Visual Studio 2022 с .NET 8. Сначала запустите Django API, затем приложение. Администратор входит теми же учётными данными, что и на сайте; JWT используется для запросов модерации.

## Android
Откройте `mobile_android` в Android Studio. Для эмулятора API доступен по `http://10.0.2.2:8000/`. Для физического телефона замените адрес в `MainActivity.kt` на LAN IP компьютера и убедитесь, что устройства находятся в одной сети.

## Возможности
- Поиск публикаций и фильтр по тегам;
- регистрация, вход и выход;
- создание статей с отправкой на модерацию;
- просмотр статей, комментарии и лайки;
- модерация и управление через Django Admin и C# клиент;
- REST API с JWT-аутентификацией.
