# Download and setup Maven
$MavenVersion = "3.9.6"
$MavenUrl = "https://archive.apache.org/dist/maven/maven-3/$MavenVersion/binaries/apache-maven-$MavenVersion-bin.zip"
$MavenPath = "$env:USERPROFILE\.m2\maven"
$MavenZip = "$env:TEMP\apache-maven-$MavenVersion-bin.zip"

Write-Host "Downloading Maven $MavenVersion..."
Invoke-WebRequest -Uri $MavenUrl -OutFile $MavenZip -UseBasicParsing

Write-Host "Extracting Maven..."
Expand-Archive -Path $MavenZip -DestinationPath "$env:USERPROFILE\.m2" -Force

Write-Host "Setting up Maven path..."
$MavenHome = "$env:USERPROFILE\.m2\apache-maven-$MavenVersion"

Write-Host "Maven installed at: $MavenHome"
Write-Host "Add to PATH: $MavenHome\bin"

# Test Maven
& "$MavenHome\bin\mvn.cmd" -version
