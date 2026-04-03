@REM ----------------------------------------------------------------------------
@REM Maven Start Up Batch script
@REM ----------------------------------------------------------------------------
@REM This is a simplified Maven wrapper that downloads and uses Maven
@REM ----------------------------------------------------------------------------

@IF EXIST "%~dp0\.mvn\wrapper\maven-wrapper.jar" (
  @set MAVEN_WRAPPER_JAR=%~dp0\.mvn\wrapper\maven-wrapper.jar
) ELSE (
  @echo Maven wrapper not found. Please install Maven or use an IDE to build.
  @echo Downloading Maven wrapper...
  @powershell -Command "Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar' -OutFile '%~dp0\.mvn\wrapper\maven-wrapper.jar'" 2>nul
  @set MAVEN_WRAPPER_JAR=%~dp0\.mvn\wrapper\maven-wrapper.jar
)

@set MAVEN_PROJECTBASEDIR=%~dp0
@set WRAPPER_JAR_PATH=%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar

@IF NOT EXIST "%WRAPPER_JAR_PATH%" (
  @echo Please download Maven from https://maven.apache.org/download.cgi
  @echo Or install via Chocolatey: choco install maven
  @exit /b 1
)

@set MAVEN_CMD_LINE_ARGS=%*

@set JAVA_EXE=java
@where java >nul 2>&1 || (
  @echo Java not found. Please install Java 17+ and add it to PATH.
  @exit /b 1
)

@set MAVEN_OPTS=-Xmx256m

@"%JAVA_EXE%" %MAVEN_OPTS% -jar "%WRAPPER_JAR_PATH%" %MAVEN_CMD_LINE_ARGS%
