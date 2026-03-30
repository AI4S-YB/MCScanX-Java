@echo off
echo Installing MCScanX JAR to TBtools project...

REM Create lib directory if it doesn't exist
if not exist "D:\NetbeansProject2\TBtools\lib" mkdir "D:\NetbeansProject2\TBtools\lib"

REM Copy JAR file
copy "J:\ClaudeCodeDev\MCScanX_JavaVersion\dist\mcscanx-java.jar" "D:\NetbeansProject2\TBtools\lib\"

if %ERRORLEVEL% == 0 (
    echo SUCCESS: MCScanX JAR installed to D:\NetbeansProject2\TBtools\lib\
    echo You can now add this JAR to your TBtools project classpath in NetBeans.
) else (
    echo ERROR: Failed to copy JAR file. Check paths and permissions.
)

pause