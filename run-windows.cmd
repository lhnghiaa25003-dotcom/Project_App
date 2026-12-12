@echo off
cd /d "%~dp0"
if not exist "lib\javafx-graphics-21.0.5-win.jar" (
  if exist "dist\NOVA-Smart-Setup-1.0.0-Windows-x64.exe" (
    start "" "dist\NOVA-Smart-Setup-1.0.0-Windows-x64.exe"
    exit /b
  )
  echo Build the project on Windows, or run the supplied Windows installer.
  pause
  exit /b 1
)
java -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Ho_Chi_Minh -Dnova.home="%~dp0" -cp "target\nova-smart-1.0.0.jar;lib\*" com.nova.smart.Launcher
pause
