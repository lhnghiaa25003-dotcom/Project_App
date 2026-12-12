Unicode true
!include "MUI2.nsh"
!include "x64.nsh"
!include "WinVer.nsh"
!include "LogicLib.nsh"
!ifndef PAYLOAD
 !define PAYLOAD "payload"
!endif
!ifndef OUTPUT
 !define OUTPUT "NOVA-Smart-Setup-1.0.0-Windows-x64.exe"
!endif
Name "NOVA Smart 1.0.0"
OutFile "${OUTPUT}"
InstallDir "$LOCALAPPDATA\Programs\NOVA Smart"
InstallDirRegKey HKCU "Software\NOVA Smart" "InstallDir"
RequestExecutionLevel user
SetCompressor /SOLID lzma
SetCompressorDictSize 32
BrandingText "NOVA Smart - Sales and Inventory"
Icon "nova.ico"
UninstallIcon "nova.ico"
VIProductVersion "1.0.0.0"
VIAddVersionKey /LANG=1033 "ProductName" "NOVA Smart"
VIAddVersionKey /LANG=1033 "FileDescription" "NOVA Smart Windows x64 Setup"
VIAddVersionKey /LANG=1033 "FileVersion" "1.0.0"
VIAddVersionKey /LANG=1033 "LegalCopyright" "NOVA Retail"
!define MUI_ABORTWARNING
!define MUI_FINISHPAGE_RUN "$INSTDIR\NOVA Smart.exe"
!define MUI_FINISHPAGE_RUN_TEXT "Chay NOVA Smart"
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "Vietnamese"
!insertmacro MUI_LANGUAGE "English"
Function .onInit
 ${IfNot} ${AtLeastWin10}
  MessageBox MB_OK|MB_ICONSTOP "NOVA Smart requires Windows 10 or Windows 11."
  Abort
 ${EndIf}
 ${IfNot} ${RunningX64}
  MessageBox MB_OK|MB_ICONSTOP "NOVA Smart requires 64-bit Windows 10 or Windows 11."
  Abort
 ${EndIf}
 SetRegView 64
 System::Call 'kernel32::OpenMutexW(i 0x100000, i 0, w "Local\NOVA-Smart-Desktop") p.r0'
 ${If} $0 != 0
  System::Call 'kernel32::CloseHandle(p r0)'
  MessageBox MB_OK|MB_ICONINFORMATION "Close NOVA Smart before installing or upgrading."
  Abort
 ${EndIf}
FunctionEnd
Function un.onInit
 SetRegView 64
 System::Call 'kernel32::OpenMutexW(i 0x100000, i 0, w "Local\NOVA-Smart-Desktop") p.r0'
 ${If} $0 != 0
  System::Call 'kernel32::CloseHandle(p r0)'
  MessageBox MB_OK|MB_ICONINFORMATION "Close NOVA Smart before uninstalling."
  Abort
 ${EndIf}
FunctionEnd
Section "NOVA Smart" MainSection
 SetShellVarContext current
 SetOutPath "$INSTDIR"
 File /r "${PAYLOAD}/*"
 WriteUninstaller "$INSTDIR\Uninstall.exe"
 CreateDirectory "$SMPROGRAMS\NOVA Smart"
 CreateShortCut "$SMPROGRAMS\NOVA Smart\NOVA Smart.lnk" "$INSTDIR\NOVA Smart.exe"
 CreateShortCut "$SMPROGRAMS\NOVA Smart\Uninstall.lnk" "$INSTDIR\Uninstall.exe"
 CreateShortCut "$DESKTOP\NOVA Smart.lnk" "$INSTDIR\NOVA Smart.exe"
 WriteRegStr HKCU "Software\NOVA Smart" "InstallDir" "$INSTDIR"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\NOVA Smart" "DisplayName" "NOVA Smart"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\NOVA Smart" "DisplayVersion" "1.0.0"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\NOVA Smart" "Publisher" "NOVA Retail"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\NOVA Smart" "InstallLocation" "$INSTDIR"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\NOVA Smart" "DisplayIcon" "$INSTDIR\NOVA Smart.exe"
 WriteRegStr HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\NOVA Smart" "UninstallString" '$\"$INSTDIR\Uninstall.exe$\"'
 WriteRegDWORD HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\NOVA Smart" "NoModify" 1
 WriteRegDWORD HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\NOVA Smart" "NoRepair" 1
SectionEnd
Section "Uninstall"
 SetShellVarContext current
 Delete "$DESKTOP\NOVA Smart.lnk"
 Delete "$SMPROGRAMS\NOVA Smart\NOVA Smart.lnk"
 Delete "$SMPROGRAMS\NOVA Smart\Uninstall.lnk"
 RMDir "$SMPROGRAMS\NOVA Smart"
 RMDir /r "$INSTDIR\runtime"
 RMDir /r "$INSTDIR\app"
 Delete "$INSTDIR\NOVA Smart.exe"
 Delete "$INSTDIR\Uninstall.exe"
 Delete "$INSTDIR\Diagnose-NOVA.cmd"
 Delete "$INSTDIR\README-WINDOWS.txt"
 Delete "$INSTDIR\db.properties.example"
 Delete "$INSTDIR\NSIS-LICENSE.txt"
 RMDir "$INSTDIR"
 DeleteRegKey HKCU "Software\NOVA Smart"
 DeleteRegKey HKCU "Software\Microsoft\Windows\CurrentVersion\Uninstall\NOVA Smart"
 ; User data in LOCALAPPDATA\NOVA Smart is intentionally preserved.
SectionEnd
