# 1k5-felix_liden

## Kor lokalt

Satt API-nyckel i PowerShell innan appen startas:

```powershell
$env:JAVA_HOME='din java_home' (Vid behov)
$env:Path="$env:JAVA_HOME\bin;$env:Path"
$env:OPENAI_API_KEY='din-riktiga-api-nyckel'
.\mvnw.cmd spring-boot:run
```

## Kor tester

```powershell
$env:JAVA_HOME='din java_home' (Vid behov)
$env:Path="$env:JAVA_HOME\bin;$env:Path"
$env:OPENAI_API_KEY='din-riktiga-api-nyckel'
.\mvnw.cmd test
```

## Demo av kantfall

Starta appen med en lokal demo-endpoint som extern AI-url.

Timeout med mycket lag read timeout:

```powershell
$env:OPENAI_API_KEY='test-key'
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--openai.api.url=http://localhost:8080/api/demo/ai/timeout --openai.read-timeout-ms=100"
```

HTTP 429 och retry/backoff:

```powershell
$env:OPENAI_API_KEY='test-key'
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--openai.api.url=http://localhost:8080/api/demo/ai/rate-limit"
```

Trasigt AI-svar:

```powershell
$env:OPENAI_API_KEY='test-key'
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.arguments=--openai.api.url=http://localhost:8080/api/demo/ai/broken-response"
```

Anropa analys-endpointen i en annan terminal:

```powershell
Invoke-RestMethod -Method Post -Uri 'http://localhost:8080/api/ai/analyze' -ContentType 'application/json' -Body '{"text":"Analysera den har texten"}'
```
