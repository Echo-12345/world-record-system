param(
    [Parameter(Mandatory=$true)][string]$DbHost,
    [int]$Port = 3306,
    [Parameter(Mandatory=$true)][string]$User,
    [Parameter(Mandatory=$true)][string]$Database,
    [string]$MysqlExe = 'D:\MySQL\bin\mysql.exe',
    [switch]$DryRun
)

$ErrorActionPreference = 'Stop'

if (-not (Test-Path -LiteralPath $MysqlExe)) {
    throw "找不到 mysql.exe：$MysqlExe"
}

$projectRoot = Split-Path -Parent $PSScriptRoot
$sqlFiles = @(
    (Join-Path $projectRoot 'deploy\mysql\01_schema.sql'),
    (Join-Path $projectRoot 'deploy\mysql\02_seed.sql')
)

foreach ($file in $sqlFiles) {
    if (-not (Test-Path -LiteralPath $file)) {
        throw "找不到 SQL 文件：$file"
    }
}

$password = ''
if (-not $DryRun) {
    $secure = Read-Host "请输入云 MySQL 密码" -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        $password = [Runtime.InteropServices.Marshal]::PtrToStringAuto($bstr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
    $env:MYSQL_PWD = $password
}

try {
    foreach ($file in $sqlFiles) {
        $fileName = Split-Path -Leaf $file
        $command = '"' + $MysqlExe + '" --default-character-set=utf8mb4 -h "' + $DbHost + '" -P ' + $Port + ' -u "' + $User + '" "' + $Database + '" < "' + $file + '"'

        if ($DryRun) {
            Write-Host "[DryRun] 将执行：$command" -ForegroundColor Yellow
            continue
        }

        Write-Host "正在导入 $fileName ..." -ForegroundColor Cyan
        cmd /c $command
        if ($LASTEXITCODE -ne 0) {
            throw "导入失败：$file"
        }
    }

    if (-not $DryRun) {
        Write-Host '数据库导入完成！' -ForegroundColor Green
    }
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    $password = ''
}