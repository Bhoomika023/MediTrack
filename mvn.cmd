@echo off
REM Portable Maven runner for MediTrack (delegates to Maven Wrapper, MAVEN_HOME, or PATH)
if exist "%~dp0mvnw.cmd" (
    call "%~dp0mvnw.cmd" %*
    exit /b %ERRORLEVEL%
)
if defined MAVEN_HOME if exist "%MAVEN_HOME%\bin\mvn.cmd" (
    call "%MAVEN_HOME%\bin\mvn.cmd" %*
    exit /b %ERRORLEVEL%
)
mvn %*
