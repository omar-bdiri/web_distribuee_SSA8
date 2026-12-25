# Tests de bout en bout du microservice candidature (OpenFeign -> candidat, job)
# Lancement : powershell -ExecutionPolicy Bypass -File tests-candidature.ps1
param([switch]$Panne)
$api  = "http://localhost:8085/mic3/candidature/applications"
$cand = "http://localhost:8081/api/candidates"
$jobs = "http://localhost:8082/api/jobs"

function Appel($methode, $url, $corps) {
  $p = @{ Method = $methode; Uri = $url; UseBasicParsing = $true; TimeoutSec = 60 }
  if ($corps) { $p.Body = ($corps | ConvertTo-Json); $p.ContentType = "application/json" }
  try { $r = Invoke-WebRequest @p; return @{ code = [int]$r.StatusCode; texte = [string]$r.Content } }
  catch {
    if (-not $_.Exception.Response) { return @{ code = 0; texte = $_.Exception.Message } }
    $code = [int]$_.Exception.Response.StatusCode
    $texte = [string]$_.ErrorDetails.Message
    if (-not $texte) { try { $texte = (New-Object IO.StreamReader($_.Exception.Response.GetResponseStream())).ReadToEnd() } catch {} }
    return @{ code = $code; texte = $texte }
  }
}
function Test($nom, $attendu, $r) {
  if ($r.code -eq $attendu) { Write-Host ("[OK]     {0} -> {1}" -f $nom, $r.code) -ForegroundColor Green }
  else { Write-Host ("[ECHEC]  {0} -> {1} (attendu {2})" -f $nom, $r.code, $attendu) -ForegroundColor Red }
  if ($r.texte) { Write-Host ("         " + $r.texte.Substring(0, [Math]::Min(330, $r.texte.Length))) }
}

if ($Panne) {
  Test "9. Candidat arrete" 503 (Appel "POST" $api @{ candidateId = 1; jobId = 1; motivation = "Test panne" })
  exit
}

# Les services necessaires repondent-ils ?
foreach ($port in 8761, 8081, 8082, 8085) {
  if (-not (Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue)) {
    Write-Host "Le port $port est eteint : lancez ce service puis recommencez." -ForegroundColor Red; exit 1 }
}
$ouverts = @((Invoke-RestMethod $jobs) | ForEach-Object { $_ } | Where-Object { $_.available })
if ($ouverts.Count -lt 2) { Write-Host "Il faut au moins 2 offres ouvertes dans JOB." -ForegroundColor Red; exit 1 }
$job1 = $ouverts[0].id; $job2 = $ouverts[1].id

# Candidat de test qui n'a encore aucune candidature
$id = $null
foreach ($i in 1..50) {
  $c = Invoke-RestMethod -Method Post -Uri $cand -ContentType "application/json" -Body (@{ firstname = "Syrine"; lastname = "Test"; email = "syrine$([guid]::NewGuid().ToString('N').Substring(0,10))@example.com" } | ConvertTo-Json)
  if ((Appel "GET" "$api`?candidateId=$($c.id)").texte -eq "[]") { $id = $c.id; break }
}
if (-not $id) { Write-Host "Impossible de preparer un candidat de test." -ForegroundColor Red; exit 1 }
Write-Host "`nCandidat $id, offres $job1 et $job2`n"

$r = Appel "POST" $api @{ candidateId = $id; jobId = $job1; motivation = "Je souhaite rejoindre votre equipe" }
Test "1. Postuler (candidat et job existants)" 201 $r
$app = $null; if ($r.code -eq 201) { $app = ($r.texte | ConvertFrom-Json).id }
Test "2. Postuler une deuxieme fois" 409 (Appel "POST" $api @{ candidateId = $id; jobId = $job1; motivation = "Encore moi" })
try {
  Appel "PATCH" "$jobs/$job2/availability?available=false" | Out-Null
  Test "3. Postuler a un job ferme" 409 (Appel "POST" $api @{ candidateId = $id; jobId = $job2; motivation = "Test" })
} finally { Appel "PATCH" "$jobs/$job2/availability?available=true" | Out-Null }
Test "4. Candidat inexistant" 404 (Appel "POST" $api @{ candidateId = 999999; jobId = $job1; motivation = "Test" })
Test "5. Date dans le futur" 400 (Appel "POST" $api @{ candidateId = $id; jobId = $job2; motivation = "Test"; applicationDate = (Get-Date).AddDays(10).ToString("yyyy-MM-dd") })
Test "6. Motivation absente" 400 (Appel "POST" $api @{ candidateId = $id; jobId = $job2 })
if ($app) {
  Test "7. Modifier la motivation (PUT)" 200 (Appel "PUT" "$api/$app" @{ motivation = "Motivation modifiee" })
  Test "8. Lire la candidature enrichie (GET)" 200 (Appel "GET" "$api/$app")
}
Write-Host "`nReste le test 503 : arretez Candidat, puis relancez avec -Panne"
