@echo off
chcp 65001 >nul
cd /d "%~dp0web_jango"
if not exist .venv\Scripts\python.exe (
  echo Создаём виртуальное окружение...
  py -m venv .venv
)
call .venv\Scripts\activate.bat
if not exist .venv\wiki_requirements_installed.flag (
  echo Устанавливаем зависимости. Для этого нужен интернет...
  python -m pip install --upgrade pip
  pip install -r requirements.txt
  if errorlevel 1 (pause & exit /b 1)
  echo ready>.venv\wiki_requirements_installed.flag
)
python manage.py migrate
python manage.py runserver 0.0.0.0:8000
pause
