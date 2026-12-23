$ErrorActionPreference = 'Stop'
$api = 'http://localhost:8080/api'
function Send-JobRequest($method, $path, $data) {
    $payload = [Text.Encoding]::UTF8.GetBytes(($data | ConvertTo-Json))
    Invoke-RestMethod -Uri "$api/$path" -Method $method -ContentType 'application/json' -Body $payload
}
$company = Send-JobRequest POST companies @{name='Orbit'; description='Software'; website='https://example.org'}
$job = @{companyId=$company.id; title='Java Developer'; description='Backend'; requirements='Java 21'; salary=120000; status='ACTIVE'}
$vacancy = Send-JobRequest POST vacancies $job
$vacancy
$person = Send-JobRequest POST candidates @{name='Anna'; email='anna@example.org'; skills=@('Java')}
$application = Send-JobRequest POST applications @{candidateId=$person.id; vacancyId=$vacancy.id; letter='Hello'}
$application
Invoke-RestMethod -Method Patch -Uri "$api/applications/$($application.id)/review"
Invoke-RestMethod -Uri "$api/candidates/$($person.id)/applications"
$job.status = 'CLOSED'
Send-JobRequest PUT "vacancies/$($vacancy.id)" $job
$second = Send-JobRequest POST candidates @{name='Ivan'; email='ivan@example.org'; skills=@('Java')}
try {
    Send-JobRequest POST applications @{candidateId=$second.id; vacancyId=$vacancy.id}
    throw 'Expected HTTP 409'
} catch {
    if ([int]$_.Exception.Response.StatusCode -ne 409) { throw }
    Write-Host 'OK: HTTP 409 - vacancy closed'
}
