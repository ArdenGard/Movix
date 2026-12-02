@echo off
rem Compila o projeto e executa um comando. Exemplo: .\run.cmd cartpole
rem Com SKIP_BUILD=1 nao compila, para rodar varios processos ao mesmo tempo.
setlocal
cd /d "%~dp0"
if "%SKIP_BUILD%"=="1" goto run
call "%~dp0mvnw.cmd" -q -B -ntp compile dependency:build-classpath -Dmdep.outputFile=target\classpath.txt -Dmdep.includeScope=compile
if errorlevel 1 exit /b 1
:run
for /f "usebackq delims=" %%i in ("target\classpath.txt") do set "CP=%%i"
java --enable-native-access=ALL-UNNAMED -Dorg.slf4j.simpleLogger.defaultLogLevel=warn -Dai.djl.pytorch.num_interop_threads=1 -Dai.djl.pytorch.num_threads=1 -cp "target\classes;%CP%" movix.app.Main %*
exit /b %errorlevel%
