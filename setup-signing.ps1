# Run locally, never in a public CI job. Do not paste passwords into chat.
$ErrorActionPreference = 'Stop'
$repo = 'moyassin1000/RecoverChat'
$envName = 'play-release'
$folder = Join-Path $env:USERPROFILE 'RecoverChat-Signing'
$key = Join-Path $folder 'recoverchat-upload.p12'
$alias = 'recoverchat'
if (-not (Get-Command keytool -ErrorAction SilentlyContinue)) { throw 'Install Java JDK 17+ and add keytool to PATH.' }
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw 'Install GitHub CLI (gh) first.' }
gh auth status
if ($LASTEXITCODE -ne 0) { gh auth login; if ($LASTEXITCODE -ne 0) { throw 'GitHub login failed.' } }
$login = gh api user --jq .login
if ($LASTEXITCODE -ne 0 -or $login -ne 'moyassin1000') { throw 'Use the moyassin1000 GitHub account.' }
gh api "repos/$repo/environments/$envName" --silent 2>$null
if ($LASTEXITCODE -ne 0) {
  gh api --method PUT "repos/$repo/environments/$envName" --silent
  if ($LASTEXITCODE -ne 0) { throw 'Could not create signing environment.' }
}
$secretNames = gh secret list --repo $repo --env $envName --json name --jq '.[].name'
if ($LASTEXITCODE -ne 0) { throw 'Cannot check existing secrets; stopping.' }
if (@($secretNames | Where-Object { $_ -like 'RC_*' }).Count -gt 0) { throw 'Existing RecoverChat signing secrets found. Do not replace them. Use the existing key and complete missing configuration manually.' }
New-Item -ItemType Directory -Force -Path $folder | Out-Null
if (-not (Test-Path $key)) {
  Write-Host 'Only generate a new key if RecoverChat has NEVER registered an upload key in Play Console.'
  if ((Read-Host 'Type NEW only for a first-time key') -ne 'NEW') { throw 'Stopped without generating a key.' }
}
$secure = Read-Host 'Enter permanent keystore password (at least 12 characters)' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
  $env:RC_LOCAL_PASS = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
  if ($env:RC_LOCAL_PASS.Length -lt 12) { throw 'Use at least 12 characters.' }
  if (-not (Test-Path $key)) {
    keytool -genkeypair -keystore $key -storetype PKCS12 -storepass:env RC_LOCAL_PASS -keypass:env RC_LOCAL_PASS -alias $alias -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=RecoverChat, O=RecoverChat'
    if ($LASTEXITCODE -ne 0) { throw 'Key generation failed.' }
  }
  $cert = Join-Path $folder 'recoverchat-upload.cer'
  keytool -exportcert -keystore $key -storepass:env RC_LOCAL_PASS -alias $alias -file $cert
  if ($LASTEXITCODE -ne 0) { throw 'Cannot read existing key.' }
  $fingerprint = (Get-FileHash $cert -Algorithm SHA256).Hash
  $fingerprint | Set-Content (Join-Path $folder 'certificate.sha256')
  Write-Host "Certificate SHA-256: $fingerprint"
  Write-Host "Back up $key and remember its password. Do not share the private key."
  $values = @{
    RC_UPLOAD_KEYSTORE_BASE64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($key))
    RC_STORE_PASSWORD = $env:RC_LOCAL_PASS
    RC_KEY_ALIAS = $alias
    RC_KEY_PASSWORD = $env:RC_LOCAL_PASS
    RC_CERT_SHA256 = $fingerprint
  }
  foreach ($name in $values.Keys) {
    $values[$name] | gh secret set $name --repo $repo --env $envName
    if ($LASTEXITCODE -ne 0) { throw "Secret setup failed at $name. Existing key is preserved; complete remaining secrets without generating a new key." }
  }
  gh workflow run sign-play-release.yml --repo $repo --ref main -f variant=commercial
  if ($LASTEXITCODE -ne 0) { throw 'Secrets configured; run Signed APK and AAB manually from GitHub Actions.' }
  Write-Host 'Signing workflow started. Keep the local key backed up.'
} finally {
  Remove-Item Env:RC_LOCAL_PASS -ErrorAction SilentlyContinue
  [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)
}
