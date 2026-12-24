chcp.com 65001 > $null
$OutputEncoding = [Console]::InputEncoding = [Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
$env:MAVEN_OPTS = "$env:MAVEN_OPTS -Djavax.net.ssl.trustStoreType=Windows-ROOT -Djavax.net.ssl.trustStore=NONE -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8"
$env:JAVA_HOME = Join-Path $PSScriptRoot '.tools/jdk21.0.13_1'
& "$PSScriptRoot/.tools/apache-maven-3.9.9/bin/mvn.cmd" "-Dmaven.repo.local=$PSScriptRoot/.tools/repository" @args
exit $LASTEXITCODE
