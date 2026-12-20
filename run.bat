@echo off
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out @sources.txt
del sources.txt

if "%1"=="--demo" (
    java -cp out com.ibmprep.cpa.Main --demo
) else (
    java -cp out com.ibmprep.cpa.Main
)
