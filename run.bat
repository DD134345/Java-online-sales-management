@echo off
rem FreshLink - builds the project the first time, then starts it.
cd /d "%~dp0"
if not exist "UI\UX\target\FreshLink.jar" (
    echo Building FreshLink with Maven...
    call mvn -q install -DskipTests
    if errorlevel 1 (
        echo Build failed. Check that JDK 21 and Maven are installed.
        pause
        exit /b 1
    )
)
java -jar "UI\UX\target\FreshLink.jar"
