# Builds build\alfheim_olditems-1.1.2-mc1.7.2.jar with JDK 8 and nothing downloaded: the Minecraft
# and Forge classes and the renaming tool come from a checkout of Baritone1.7 that was built once.
param(
    # a client of Minecraft 1.6.4: adds its picture of the rose, which is Mojang's. For yourself only.
    [string]$OldClient,
    [string]$Toolkit = (Join-Path (Split-Path $PSScriptRoot) 'Baritone1.7'),
    [string]$Jdk = 'C:\Program Files\Java\jdk1.8.0_202',
    [string]$GradleCache = (Join-Path $env:USERPROFILE '.gradle\caches\modules-2\files-2.1')
)
$ErrorActionPreference = 'Stop'
$version = '1.1.2'
$mc = Join-Path $Toolkit 'build\mc'
$mcp = Join-Path $mc 'forge-1.7.2-10.12.2.1161-mc172-mcp.jar'
$out = Join-Path $PSScriptRoot 'build'
$classes = Join-Path $out 'classes'
if (Test-Path $classes) { Remove-Item -Recurse -Force $classes }
New-Item -ItemType Directory -Force $classes | Out-Null

$sources = Get-ChildItem (Join-Path $PSScriptRoot 'src\main\java') -Recurse -Filter *.java | ForEach-Object FullName
$libraries = "$mcp;" + (Get-Content (Join-Path $Toolkit 'build\compile-classpath.txt') -Raw).Trim()
& "$Jdk\bin\javac.exe" -nowarn -proc:none -source 1.7 -target 1.7 -bootclasspath "$Jdk\jre\lib\rt.jar" -encoding UTF-8 -cp $libraries -d $classes $sources
if ($LASTEXITCODE) { throw 'javac failed' }
Copy-Item (Join-Path $PSScriptRoot 'src\main\resources\*') $classes -Recurse
if ($OldClient) {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip = [IO.Compression.ZipFile]::OpenRead($OldClient)
    try {
        $rose = 'assets/minecraft/textures/blocks/flower_rose.png'
        $to = Join-Path $classes $rose
        New-Item -ItemType Directory -Force (Split-Path $to) | Out-Null
        [IO.Compression.ZipFileExtensions]::ExtractToFile($zip.GetEntry($rose), $to, $true)
    } finally { $zip.Dispose() }
}
$dev = Join-Path $out 'olditems-dev.jar'
& "$Jdk\bin\jar.exe" cf $dev -C $classes .
if ($LASTEXITCODE) { throw 'jar failed' }

$tools = @(Join-Path $Toolkit 'buildtools\build\libs\buildtools.jar')
foreach ($lib in 'org.ow2.asm\asm\9.7', 'org.ow2.asm\asm-commons\9.7', 'org.ow2.asm\asm-tree\9.7', 'org.tukaani\xz\1.9', 'com.nothome\javaxdelta\2.0.1', 'org.codehaus.mojo\animal-sniffer\1.23') {
    $tools += Get-ChildItem (Join-Path $GradleCache $lib) -Recurse -Filter *.jar | Where-Object Name -notmatch 'sources' | Select-Object -First 1 -ExpandProperty FullName
}
$jarFile = Join-Path $out "alfheim_olditems-$version-mc1.7.2$(if ($OldClient) { '-with-rose' }).jar"
& "$Jdk\bin\java.exe" -cp ($tools -join ';') btools.Main reobf $dev $jarFile (Join-Path $mc 'reobf.map') $mcp
if ($LASTEXITCODE) { throw 'renaming failed' }
Get-Item $jarFile
