@echo off
rem Abre o SUMO-GUI em tempo real (caxambu, cenario alto) com o PPO escolhido no semaforo.
rem Opcional: controlador (ppo, atuado ou webster) e seed. Exemplo: caxambu-alto.cmd atuado
cd /d "%~dp0.."
if exist target\classpath.txt set SKIP_BUILD=1
call run.cmd demo caxambu alto %*
pause
