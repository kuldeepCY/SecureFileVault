@echo off
echo Compiling project...

dir /s /b src\main\java\com\securevault\*.java > sources.txt

javac -cp "libs/mysql-connector-j-8.3.0.jar;libs/jbcrypt-0.4.jar" -d out @sources.txt

if %errorlevel% neq 0 (
    echo Compile failed! Check errors above.
    del sources.txt
    pause
    exit /b
)

del sources.txt

echo Running project...
java -cp "out;libs/mysql-connector-j-8.3.0.jar;libs/jbcrypt-0.4.jar" com.securevault.Main

pause