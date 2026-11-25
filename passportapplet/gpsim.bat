@echo off
setlocal

set GP_JAR=.\gp\gp.jar
set READER_NAME=Oracle Java Card PCSC Reader 2
set SIM_KEY=404142434445464748494A4B4C4D4E4F

java -jar "%GP_JAR%" --reader "%READER_NAME%" --key %SIM_KEY% %*

endlocal