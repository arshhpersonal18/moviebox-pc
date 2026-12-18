!include "MUI2.nsh"
!include "LogicLib.nsh"

!define PRODUCT_NAME "Moviebox PC"
!define PRODUCT_VERSION "2.0.0"
!define PRODUCT_PUBLISHER "Arshit Gautam (@arshhispro)"
!define PRODUCT_WEB_SITE "https://moviebox-v2.vercel.app"
!define UNINSTALL_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\MovieboxPC"

Name "${PRODUCT_NAME} ${PRODUCT_VERSION}"
OutFile "..\..\dist\Moviebox-Setup.exe"
InstallDir "$LOCALAPPDATA\Programs\Moviebox"
InstallDirRegKey HKCU "${UNINSTALL_KEY}" "InstallLocation"
RequestExecutionLevel user
Unicode True

!define MUI_ICON "..\..\resources\Moviebox.ico"
!define MUI_UNICON "..\..\resources\Moviebox.ico"
!define MUI_ABORTWARNING

!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_LICENSE "..\..\LICENSE"
!insertmacro MUI_PAGE_COMPONENTS
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!define MUI_FINISHPAGE_RUN "$INSTDIR\Moviebox.exe"
!define MUI_FINISHPAGE_RUN_TEXT "Launch ${PRODUCT_NAME}"
!insertmacro MUI_PAGE_FINISH

!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_UNPAGE_FINISH

!insertmacro MUI_LANGUAGE "English"

VIProductVersion "2.0.0.0"
VIAddVersionKey "ProductName" "${PRODUCT_NAME}"
VIAddVersionKey "CompanyName" "${PRODUCT_PUBLISHER}"
VIAddVersionKey "FileDescription" "${PRODUCT_NAME} Installer"
VIAddVersionKey "FileVersion" "${PRODUCT_VERSION}"
VIAddVersionKey "ProductVersion" "${PRODUCT_VERSION}"
VIAddVersionKey "LegalCopyright" "MIT License (c) 2026 Arshit Gautam"

Function .onInit
  ReadRegStr $0 HKCU "${UNINSTALL_KEY}" "InstallLocation"
  ${If} $0 != ""
    IfFileExists "$0\Moviebox.exe" 0 done
      MessageBox MB_YESNOCANCEL|MB_ICONINFORMATION "${PRODUCT_NAME} is already installed at:$\r$\n$0$\r$\n$\r$\nClick YES to Repair / Upgrade application files (your watchlist, history, and settings in %LOCALAPPDATA%\Moviebox will be preserved).$\r$\nClick NO to choose a different folder, or CANCEL to exit." IDYES repair IDNO done
      Abort
    repair:
      StrCpy $INSTDIR $0
  ${EndIf}
  done:
FunctionEnd

Section "Moviebox PC (Required)" SecMain
  SectionIn RO
  SetOutPath "$INSTDIR"
  File /r "..\..\composeApp\build\compose\binaries\main\app\Moviebox\*.*"

  WriteUninstaller "$INSTDIR\Uninstall.exe"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayName" "${PRODUCT_NAME}"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayVersion" "${PRODUCT_VERSION}"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "Publisher" "${PRODUCT_PUBLISHER}"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "URLInfoAbout" "${PRODUCT_WEB_SITE}"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayIcon" "$INSTDIR\Moviebox.exe"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${UNINSTALL_KEY}" "UninstallString" "$\"$INSTDIR\Uninstall.exe$\""
  WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoModify" 1
  WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoRepair" 0
SectionEnd

Section "Start Menu Shortcut" SecStartMenu
  CreateDirectory "$SMPROGRAMS\Moviebox"
  CreateShortcut "$SMPROGRAMS\Moviebox\Moviebox PC.lnk" "$INSTDIR\Moviebox.exe" "" "$INSTDIR\Moviebox.exe" 0
  CreateShortcut "$SMPROGRAMS\Moviebox\Uninstall Moviebox PC.lnk" "$INSTDIR\Uninstall.exe" "" "$INSTDIR\Uninstall.exe" 0
SectionEnd

Section /o "Desktop Shortcut" SecDesktop
  CreateShortcut "$DESKTOP\Moviebox PC.lnk" "$INSTDIR\Moviebox.exe" "" "$INSTDIR\Moviebox.exe" 0
SectionEnd

!insertmacro MUI_FUNCTION_DESCRIPTION_BEGIN
  !insertmacro MUI_DESCRIPTION_TEXT ${SecMain} "Core Moviebox PC v2.0.0 runtime and application files."
  !insertmacro MUI_DESCRIPTION_TEXT ${SecStartMenu} "Add Moviebox PC to your Windows Start Menu."
  !insertmacro MUI_DESCRIPTION_TEXT ${SecDesktop} "Create a Desktop shortcut for Moviebox PC."
!insertmacro MUI_FUNCTION_DESCRIPTION_END

Section "Uninstall"
  RMDir /r "$INSTDIR"
  Delete "$DESKTOP\Moviebox PC.lnk"
  RMDir /r "$SMPROGRAMS\Moviebox"
  DeleteRegKey HKCU "${UNINSTALL_KEY}"

  MessageBox MB_YESNO|MB_ICONQUESTION|MB_DEFBUTTON2 "Do you also want to delete your local Moviebox data (watchlist, viewing history, and settings) in %LOCALAPPDATA%\Moviebox?" IDYES remove_data IDNO keep_data
  remove_data:
    RMDir /r "$LOCALAPPDATA\Moviebox"
  keep_data:
SectionEnd
