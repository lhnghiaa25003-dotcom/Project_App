Unicode true
!include "LogicLib.nsh"
!ifndef OUTPUT
 !define OUTPUT "NOVA Smart.exe"
!endif
Name "NOVA Smart"
OutFile "${OUTPUT}"
Icon "nova.ico"
RequestExecutionLevel user
SilentInstall silent
AutoCloseWindow true
VIProductVersion "1.0.0.0"
VIAddVersionKey /LANG=1033 "ProductName" "NOVA Smart"
VIAddVersionKey /LANG=1033 "FileDescription" "NOVA Smart desktop launcher"
VIAddVersionKey /LANG=1033 "FileVersion" "1.0.0"
VIAddVersionKey /LANG=1033 "LegalCopyright" "NOVA Retail"
Section
 IfFileExists "$EXEDIR\runtime\bin\javaw.exe" runtime_ok
  MessageBox MB_OK|MB_ICONSTOP "Missing bundled Java runtime. Please reinstall NOVA Smart."
  Quit
 runtime_ok:
 System::Call 'kernel32::CreateMutexW(p 0, i 0, w "Local\NOVA-Smart-Desktop") p.r1 ?e'
 Pop $0
 ${If} $0 = 183
  MessageBox MB_OK|MB_ICONINFORMATION "NOVA Smart is already running."
  System::Call 'kernel32::CloseHandle(p r1)'
  Quit
 ${EndIf}
 SetOutPath "$LOCALAPPDATA\NOVA Smart"
 ClearErrors
 ExecWait '"$EXEDIR\runtime\bin\javaw.exe" -Dfile.encoding=UTF-8 -Duser.timezone=Asia/Ho_Chi_Minh -Dnova.packaged=true -cp "$EXEDIR\app\*" com.nova.smart.Launcher' $0
 ${If} ${Errors}
  MessageBox MB_OK|MB_ICONSTOP "Cannot start NOVA Smart. Run Diagnose-NOVA.cmd in the installation folder."
 ${ElseIf} $0 != 0
  MessageBox MB_OK|MB_ICONSTOP "NOVA Smart exited with an error. Run Diagnose-NOVA.cmd in the installation folder."
 ${EndIf}
 System::Call 'kernel32::CloseHandle(p r1)'
SectionEnd
