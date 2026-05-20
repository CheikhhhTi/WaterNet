@echo off
if not exist out mkdir out
javac -d out --source-path src -encoding UTF-8 src\com\waterdist\Main.java
if %errorlevel% neq 0 (
    echo Compilation FAILED.
    pause
    exit /b 1
)
java -cp out com.waterdist.Main
