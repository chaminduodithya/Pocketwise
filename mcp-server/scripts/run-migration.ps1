# Pocketwise Migration Script Runner
# This script helps you run the Firestore migration safely

Write-Host "=== Pocketwise Firestore Migration Helper ===" -ForegroundColor Cyan
Write-Host ""

# Check if .env file exists
if (-not (Test-Path ".env")) {
    Write-Host "ERROR: .env file not found!" -ForegroundColor Red
    Write-Host ""
    Write-Host "Please create a .env file with:" -ForegroundColor Yellow
    Write-Host "  FIRESTORE_DATABASE_ID=ai-studio-android-pocketwi-1be478dc-d4b4-4b5c-8860-8f0a4d385865"
    Write-Host "  MY_UID=your_firebase_user_uid"
    Write-Host "  FIREBASE_SERVICE_ACCOUNT_JSON='{...your service account json...}'"
    Write-Host ""
    Write-Host "Copy from .env.example and fill in your values."
    exit 1
}

# Load environment variables from .env
Write-Host "Loading environment variables from .env..." -ForegroundColor Green
Get-Content .env | ForEach-Object {
    if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
        $name = $matches[1].Trim()
        $value = $matches[2].Trim()
        [Environment]::SetEnvironmentVariable($name, $value, "Process")
    }
}

# Check required variables
$required = @("FIRESTORE_DATABASE_ID", "MY_UID", "FIREBASE_SERVICE_ACCOUNT_JSON")
$missing = @()
foreach ($var in $required) {
    if (-not [Environment]::GetEnvironmentVariable($var, "Process")) {
        $missing += $var
    }
}

if ($missing.Count -gt 0) {
    Write-Host "ERROR: Missing required environment variables:" -ForegroundColor Red
    $missing | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
    exit 1
}

Write-Host "All required variables found!" -ForegroundColor Green
Write-Host ""

# Determine mode
$mode = if ($args -contains "--execute") { "EXECUTE" } else { "DRY-RUN" }
Write-Host "Mode: $mode" -ForegroundColor $(if ($mode -eq "EXECUTE") { "Yellow" } else { "Cyan" })
Write-Host ""

if ($mode -eq "EXECUTE") {
    Write-Host "WARNING: This will write data to Firestore!" -ForegroundColor Yellow
    $confirm = Read-Host "Are you sure? Type 'yes' to continue"
    if ($confirm -ne "yes") {
        Write-Host "Migration cancelled." -ForegroundColor Yellow
        exit 0
    }
}

# Run the migration
Write-Host "Running migration..." -ForegroundColor Green
Write-Host ""

$env:NODE_NO_WARNINGS = "1"
node dist-scripts/scripts/migrate-user-data.js $args

$exitCode = $LASTEXITCODE
Write-Host ""
if ($exitCode -eq 0) {
    Write-Host "Migration completed successfully!" -ForegroundColor Green
} else {
    Write-Host "Migration failed with exit code $exitCode" -ForegroundColor Red
}

exit $exitCode
