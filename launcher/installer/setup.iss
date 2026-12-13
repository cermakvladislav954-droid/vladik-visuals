; Inno Setup script for Vladik Visuals Launcher
; Compile with: iscc setup.iss

#define MyAppName "Vladik Visuals Launcher"
#define MyAppVersion "1.0.0"
#define MyAppPublisher "Vladik Visuals"
#define MyAppURL "https://github.com/cermakvladislav954-droid/vladik-visuals"
#define MyAppExeName "vladik-visuals-launcher.exe"

[Setup]
AppId={{A1B2C3D4-E5F6-7890-ABCD-EF1234567890}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppPublisherURL={#MyAppURL}
AppSupportURL={#MyAppURL}
AppUpdatesURL={#MyAppURL}
DefaultDirName={localappdata}\{#MyAppName}
DefaultGroupName={#MyAppName}
AllowNoIcons=yes
OutputDir=../output
OutputBaseFilename=VladikVisualsLauncher_Setup_{#MyAppVersion}
SetupIconFile=../icons/icon.ico
Compression=lzma
SolidCompression=yes
WizardStyle=modern
PrivilegesRequired=lowest
ArchitecturesInstallIn64BitMode=x64
ArchitecturesAllowed=x64

[Languages]
Name: "ukrainian"; MessagesFile: "compiler:Languages\Ukrainian.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked
Name: "startup"; Description: "Автозапуск при увімкненні ПК"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[Files]
Source: "../src-tauri/target/release/bundle/msi/*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; WorkingDir: "{app}"
Name: "{commondesktop}\{#MyAppName}"; Filename: "{app}\{#MyAppExeName}"; WorkingDir: "{app}"; Tasks: desktopicon

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "{cm:LaunchProgram,{#StringChange(MyAppName, '&', '&&')}}"; Flags: nowait postinstall skipifsilent

[UninstallDelete]
Type: filesandordirs; Name: "{localappdata}\{#MyAppName}"

[Code]
var
  DownloadPage: TWizardPage;
  ProgressLabel: TLabel;

procedure InitializeWizard();
begin
  DownloadPage := CreateCustomPage(wpWelcome, 'Завантаження лаунчера', 'Очікуйте, йде завантаження останньої версії...');
  ProgressLabel := TLabel.Create(DownloadPage);
  ProgressLabel.Parent := DownloadPage.Surface;
  ProgressLabel.Left := 0;
  ProgressLabel.Top := 40;
  ProgressLabel.Width := DownloadPage.Surface.Width;
  ProgressLabel.Height := 30;
  ProgressLabel.Alignment := taCenter;
  ProgressLabel.Font.Size := 10;
  ProgressLabel.Caption := 'Підключення до GitHub...';
end;

function NextButtonClick(CurPageID: Integer): Boolean;
var
  Url, DestFile, Cmd: string;
  ResultCode: Integer;
begin
  Result := True;

  if CurPageID = DownloadPage.ID then begin
    // Download latest release from GitHub
    Url := 'https://github.com/cermakvladislav954-droid/vladik-visuals/releases/latest/download/vladik-visuals-launcher-windows-x64.msi';
    DestFile := ExpandConstant('{tmp}\vladik-visuals-launcher.msi');

    ProgressLabel.Caption := 'Завантаження інсталера...';

    Cmd := 'powershell.exe -Command "& { try { iwr -Usb ''' + Url + ''' -OutFile ''' + DestFile + ''' } catch { exit 1 } }"';
    if not Exec(Cmd, '', '', SW_HIDE, ewWaitUntilTerminated, ResultCode) or (ResultCode <> 0) then begin
      MsgBox('Не вдалося завантажити лаунчер. Перевірте інтернет з''єднання.', mbError, MB_OK);
      Result := False;
    end else begin
      ProgressLabel.Caption := 'Встановлення...';
      // Run the MSI installer
      Cmd := 'msiexec /i "' + DestFile + '" /qn';
      if not Exec(Cmd, '', '', SW_HIDE, ewWaitUntilTerminated, ResultCode) or (ResultCode <> 0) then begin
        MsgBox('Помилка встановлення.', mbError, MB_OK);
        Result := False;
      end;
    end;
  end;
end;

function ShouldSkipPage(PageID: Integer): Boolean;
begin
  // Skip welcome page, go directly to download
  Result := (PageID = wpWelcome);
end;