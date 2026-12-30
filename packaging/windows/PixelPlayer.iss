#define AppDir "..\..\build\compose\binaries\main-release\app\PixelPlayer"
#define InstallId "PixelPlayer.Desktop"

[Setup]
AppId={#InstallId}
AppName=PixelPlayer
AppPublisher=PixelPlayer
AppVersion={#AppVersion}
VersionInfoVersion={#NumericVersion}
VersionInfoProductTextVersion={#AppVersion}
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
PrivilegesRequired=lowest
DefaultDirName={localappdata}\Programs\PixelPlayer
DisableWelcomePage=no
DisableDirPage=auto
AlwaysShowDirOnReadyPage=yes
DisableProgramGroupPage=yes
WizardStyle=modern
WizardSizePercent=105,100
WizardImageFile=corners.png
WizardSmallImageFile=..\..\src\main\resources\icons\icon.png
SetupIconFile=..\..\src\main\resources\icons\icon.ico
UninstallDisplayIcon={app}\PixelPlayer.exe
OutputDir=..\..\build\compose\binaries\main-release\exe
OutputBaseFilename=PixelPlayer-v{#AppVersion}-windows-x64-setup
Compression=lzma2/fast
SolidCompression=yes

[Languages]
Name: "en"; MessagesFile: "compiler:Default.isl,languages\en.isl"
Name: "de"; MessagesFile: "compiler:Languages\German.isl,languages\de.isl"
Name: "es"; MessagesFile: "compiler:Languages\Spanish.isl,languages\es.isl"
Name: "fr"; MessagesFile: "compiler:Languages\French.isl,languages\fr.isl"
Name: "id"; MessagesFile: "languages\Indonesian.isl,languages\id.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; Flags: unchecked

[Files]
Source: "{#AppDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{userprograms}\PixelPlayer"; Filename: "{app}\PixelPlayer.exe"
Name: "{userdesktop}\PixelPlayer"; Filename: "{app}\PixelPlayer.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\PixelPlayer.exe"; Description: "{cm:LaunchProgram,PixelPlayer}"; Flags: nowait postinstall skipifsilent

[Code]
const
  AllContexts = 7;  { Machine and current user's managed and unmanaged products }
  UninstallKey = 'Software\Microsoft\Windows\CurrentVersion\Uninstall\{#InstallId}_is1';

var
  RestartPending, DeleteData: Boolean;
  PreviousDir: String;

function RegisteredDir: String;
begin
  if not RegQueryStringValue(HKCU64, UninstallKey, 'Inno Setup: App Path', Result) then
    Result := '';
end;

procedure LayoutOuterPage(Image: TBitmapImage; Heading, Body: TNewStaticText);
begin
  Image.Anchors := [akLeft, akRight, akTop, akBottom];
  Image.SetBounds(0, 0, WizardForm.OuterNotebook.Width, WizardForm.OuterNotebook.Height);
  Heading.Caption := Trim(Heading.Caption);
  Heading.SetBounds(ScaleX(32), ScaleY(36), Image.Width - ScaleX(158), Heading.Height);
  Heading.AdjustHeight;
  Body.SetBounds(Heading.Left, Heading.Top + Heading.Height + ScaleY(10), Heading.Width, Body.Height);
  Body.AdjustHeight;
end;

procedure InitializeWizard;
var
  Gap, ButtonWidth: Integer;
begin
  PreviousDir := RegisteredDir;
  if PreviousDir <> '' then
    WizardForm.DirEdit.Text := PreviousDir;

  with WizardForm do begin
    Gap := CancelButton.Left - NextButton.Left - NextButton.Width;
    ButtonWidth := CalculateButtonWidth([SetupMessage(msgButtonBack), SetupMessage(msgButtonNext),
      SetupMessage(msgButtonInstall), SetupMessage(msgButtonFinish), SetupMessage(msgButtonCancel),
      CustomMessage('UpdateButton')]);
    CancelButton.Left := CancelButton.Left + CancelButton.Width - ButtonWidth;
    CancelButton.Width := ButtonWidth;
    NextButton.Width := ButtonWidth;
    NextButton.Left := CancelButton.Left - Gap - ButtonWidth;
    BackButton.Width := ButtonWidth;
    BackButton.Left := NextButton.Left - Gap - ButtonWidth;
    ClientHeight := ScaleY(240);
    PreparingMemo.Anchors := [akLeft, akTop, akRight];
    PreparingMemo.Height := ScaleY(78);
    WelcomeLabel2.Caption := FmtMessage(CustomMessage('WelcomeText'), ['{#AppVersion}']);
    LayoutOuterPage(WizardBitmapImage, WelcomeLabel1, WelcomeLabel2);
    LayoutOuterPage(WizardBitmapImage2, FinishedHeadingLabel, FinishedLabel);
    PageDescriptionLabel.Left := PageNameLabel.Left;
    InnerNotebook.Left := PageNameLabel.Left;
    InnerNotebook.Width := ClientWidth - 2 * InnerNotebook.Left;
    InnerNotebook.Top := MainPanel.Height + ScaleY(4);
    SelectDirBitmapImage.Visible := False;
    SelectDirLabel.Visible := False;
    SelectDirBrowseLabel.Visible := False;
    DirEdit.Top := ScaleY(3);
    DirBrowseButton.Top := ScaleY(2);
    DiskSpaceLabel.Top := DirBrowseButton.Top + DirBrowseButton.Height + ScaleY(10);
    SelectTasksLabel.Visible := False;
    TasksList.Top := 0;
  end;
end;

function ShouldSkipPage(PageID: Integer): Boolean;
begin
  Result := (PreviousDir <> '') and ((PageID = wpWelcome) or (PageID = wpSelectTasks));
end;

procedure CurPageChanged(PageID: Integer);
var
  RequiredHeight: Integer;
begin
  with WizardForm do begin
    RequiredHeight := 0;
    if PageID = wpReady then begin
      ReadyMemo.Visible := False;
      ReadyLabel.Caption := Trim(ReadyMemo.Text);
      if PreviousDir <> '' then begin
        PageNameLabel.Caption := CustomMessage('UpdateTitle');
        PageDescriptionLabel.Caption := FmtMessage(CustomMessage('UpdateVersion'), ['{#AppVersion}']);
        ReadyLabel.Caption := CustomMessage('UpdateDetails') + #13#10#13#10 + ReadyLabel.Caption;
        NextButton.Caption := CustomMessage('UpdateButton');
      end;
      ReadyLabel.AdjustHeight;
      RequiredHeight := ReadyLabel.Height;
    end;
    if (PageID = wpPreparing) and PreparingLabel.Visible then begin
      RequiredHeight := PreparingLabel.Height;
      if PreparingNoRadio.Visible then
        RequiredHeight := PreparingNoRadio.Top + PreparingNoRadio.Height;
    end;
    if RequiredHeight + ScaleY(8) > InnerNotebook.Height then
      ClientHeight := ClientHeight + RequiredHeight + ScaleY(8) - InnerNotebook.Height;
    if PageID = wpFinished then begin
      NextButton.Left := CancelButton.Left;
      FinishedLabel.Caption := Trim(FinishedLabel.Caption);
      FinishedLabel.AdjustHeight;
      RunList.SetBounds(FinishedLabel.Left, FinishedLabel.Top + FinishedLabel.Height + ScaleY(8),
        FinishedLabel.Width, ScaleY(26));
      YesRadio.Left := FinishedLabel.Left;
      NoRadio.Left := FinishedLabel.Left;
    end;
  end;
end;

function ManualRemoval: String;
begin
  Result := CustomMessage('ManualRemoval');
end;

function GetFileAttributes(Path: String): LongWord;
  external 'GetFileAttributesW@kernel32.dll stdcall';

function GetTempFileName(Directory, Prefix: String; Unique: Cardinal; Buffer: String): Cardinal;
  external 'GetTempFileNameW@kernel32.dll stdcall setuponly';

function CanInstallTo(Dir: String): Boolean;
var
  Parent, Probe: String;
begin
  Result := False;
  Dir := AddBackslash(ExpandFileName(Dir));
  if PathStartsWith(Dir, ExpandConstant('{userappdata}\PixelPlayer\'), True) or
     PathStartsWith(Dir, ExpandConstant('{localappdata}\PixelPlayer\Cache\'), True) or
     ((PreviousDir = '') and FileExists(Dir + 'PixelPlayer.exe')) then Exit;

  while not DirExists(Dir) do begin
    Parent := ExtractFilePath(RemoveBackslashUnlessRoot(Dir));
    if (Parent = '') or PathSame(Parent, Dir) then Exit;
    Dir := Parent;
  end;
  SetLength(Probe, 260);
  if GetTempFileName(Dir, 'pxp', 0, Probe) <> 0 then
    Result := DeleteFile(Copy(Probe, 1, Pos(#0, Probe) - 1));
end;

function NextButtonClick(PageID: Integer): Boolean;
begin
  Result := True;
  if (PageID = wpSelectDir) and not WizardSilent and not CanInstallTo(WizardDirValue) then begin
    SuppressibleMsgBox(CustomMessage('InvalidDestination'), mbError, MB_OK, IDOK);
    Result := False;
  end;
end;

function IsLinkedFolder(const Path: String): Boolean;
begin
  Result := DirExists(Path) and ((GetFileAttributes(Path) and $400) <> 0);
end;

function FindLegacyProducts: TArrayOfString;
var
  Installer, Products, Related: Variant;
  Index: Integer;
begin
  Installer := CreateOleObject('WindowsInstaller.Installer');
  Related := Installer.RelatedProducts(Uppercase('{#LegacyUpgradeCode}'));
  SetArrayLength(Result, Related.Count);
  for Index := 0 to GetArrayLength(Result) - 1 do begin
    Result[Index] := Related.Item(Index);
    Products := Installer.ProductsEx(Result[Index], '', AllContexts);
    if Products.Count <> 1 then
      RaiseException(CustomMessage('AmbiguousContext'));
    if (Products.Item(0).InstallProperty('InstalledProductName') <> 'PixelPlayer') or
       (Products.Item(0).InstallProperty('Publisher') <> 'PixelPlayer') then
      RaiseException(CustomMessage('UnknownProduct'));
    Log('Found legacy PixelPlayer product ' + Result[Index]);
  end;
end;

function RemoveLegacyProduct(const ProductCode: String): String;
var
  Code: Integer;
  Installer, Products: Variant;
begin
  if not Exec(ExpandConstant('{sys}\msiexec.exe'), '/x ' + ProductCode + ' /norestart',
    '', SW_SHOW, ewWaitUntilTerminated, Code) then begin
    Result := SysErrorMessage(Code) + ' ' + ManualRemoval;
    Exit;
  end;
  case Code of
    0: begin
      Installer := CreateOleObject('WindowsInstaller.Installer');
      Products := Installer.ProductsEx(ProductCode, '', AllContexts);
      if Products.Count <> 0 then
        Result := CustomMessage('StillRegistered') + ' ' + ManualRemoval
      else
        Result := '';
    end;
    1602: Result := CustomMessage('RemovalCancelled') + ' ' + ManualRemoval;
    1641, 3010: begin
      RestartPending := True;
      Result := CustomMessage('RestartWindows');
    end;
  else
    Result := FmtMessage(CustomMessage('RemovalFailed'), [IntToStr(Code)]) + ' ' + ManualRemoval;
  end;
end;

function PrepareToInstall(var NeedsRestart: Boolean): String;
var
  ProductCodes: TArrayOfString;
  Index: Integer;
begin
  Result := '';
  if (PreviousDir <> '') and not PathSame(WizardDirValue, PreviousDir) then begin
    Result := CustomMessage('UsePreviousDir');
    Exit;
  end;
  if not CanInstallTo(WizardDirValue) then begin
    Result := CustomMessage('InvalidDestination');
    Exit;
  end;
  if RestartPending then begin
    Result := CustomMessage('RestartWindows');
    Exit;
  end;
  try
    ProductCodes := FindLegacyProducts;
    if GetArrayLength(ProductCodes) = 0 then Exit;
    Result := ManualRemoval;
    if WizardSilent then Exit;
    if MsgBox(CustomMessage('MigrationPrompt'),
      mbConfirmation, MB_YESNO or MB_DEFBUTTON2) <> IDYES then Exit;

    for Index := 0 to GetArrayLength(ProductCodes) - 1 do begin
      Result := RemoveLegacyProduct(ProductCodes[Index]);
      if Result <> '' then Exit;
    end;
    if GetArrayLength(FindLegacyProducts) <> 0 then
      Result := CustomMessage('StillRegistered') + ' ' + ManualRemoval;
  except
    Result := CustomMessage('VerificationFailed') + ' ' + GetExceptionMessage + ' ' + ManualRemoval;
  end;
  if Result <> '' then Log(Result);
end;

function ConfirmDataDeletion: Boolean;
var
  Dialog: TSetupForm;
  Choice: TNewCheckBox;
  Details: TNewStaticText;
  ContinueButton: TNewButton;
begin
  Dialog := CreateCustomForm(450, 170, True, True);
  try
    Dialog.Caption := CustomMessage('DataTitle');
    Choice := TNewCheckBox.Create(Dialog);
    Choice.Parent := Dialog;
    Choice.SetBounds(ScaleX(16), ScaleY(14), ScaleX(418), ScaleY(22));
    Choice.Caption := CustomMessage('DeleteData');
    Choice.Checked := False;
    Details := TNewStaticText.Create(Dialog);
    Details.Parent := Dialog;
    Details.AutoSize := False;
    Details.WordWrap := True;
    Details.SetBounds(ScaleX(16), ScaleY(43), ScaleX(418), ScaleY(78));
    Details.Caption := CustomMessage('DataDetails');
    ContinueButton := TNewButton.Create(Dialog);
    ContinueButton.Parent := Dialog;
    ContinueButton.SetBounds(ScaleX(334), ScaleY(130), ScaleX(100), ScaleY(25));
    ContinueButton.Caption := SetupMessage(msgButtonOK);
    ContinueButton.Default := True;
    ContinueButton.ModalResult := mrOk;
    Result := (Dialog.ShowModal = mrOk) and Choice.Checked;
  finally
    Dialog.Free;
  end;
end;

procedure CurUninstallStepChanged(Step: TUninstallStep);
var
  DataDir, LocalDir, CacheDir: String;
  DataRemoved, CacheRemoved: Boolean;
begin
  if (Step = usUninstall) and not UninstallSilent and not IsAdmin and
     PathSame(ExpandConstant('{app}'), RegisteredDir) then
    DeleteData := ConfirmDataDeletion;
  if (Step = usPostUninstall) and DeleteData then begin
    DataDir := ExpandConstant('{userappdata}\PixelPlayer');
    LocalDir := ExpandConstant('{localappdata}\PixelPlayer');
    CacheDir := LocalDir + '\Cache';
    if IsLinkedFolder(DataDir) or IsLinkedFolder(LocalDir) or IsLinkedFolder(CacheDir) then begin
      MsgBox(CustomMessage('LinkedData'), mbInformation, MB_OK);
      Exit;
    end;
    DataRemoved := DelTree(DataDir, True, True, True);
    CacheRemoved := DelTree(CacheDir, True, True, True);
    if not (DataRemoved and CacheRemoved) then
      MsgBox(CustomMessage('CleanupFailed'), mbError, MB_OK);
  end;
end;
