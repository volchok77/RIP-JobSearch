# ЛР 5. История и подписка на события

Кандидату нужно видеть изменения статуса своих откликов. Работодателю нужна лента по конкретной вакансии. Обе ленты читают только события, которые уже обработал потребитель Kafka из ЛР 4.

| Объект | Одна страница JSON | Подписка SSE |
|---|---|---|
| Вакансия | GET /api/vacancies/{id}/events | GET /api/vacancies/{id}/events/stream |
| Кандидат | GET /api/candidates/{id}/events | GET /api/candidates/{id}/events/stream |

## Демонстрация в двух окнах PowerShell

Сначала запустите сервер по README. В первом дополнительном окне создайте компанию, вакансию и кандидата. Функция отправляет JSON в UTF-8. Оставьте это окно открытым.

~~~powershell
$api = 'http://localhost:8080/api'
function New-JobResource($path, $fields) {
    $payload = [Text.Encoding]::UTF8.GetBytes(($fields | ConvertTo-Json))
    Invoke-RestMethod -Method Post -Uri "$api/$path" -ContentType 'application/json' -Body $payload
}
$org = New-JobResource companies @{name='Orbit'; description='IT'; website='https://example.org'}
$job = New-JobResource vacancies @{companyId=$org.id; title='Java'; description='Backend'; requirements='Spring'; salary=120000; status='ACTIVE'}
$person = New-JobResource candidates @{name='Anna'; email='anna@example.org'; skills=@('Java')}
Write-Host "Candidate ID = $($person.id), Vacancy ID = $($job.id)"
~~~

Во втором окне введите выведенный ID кандидата и запустите подписку. Строки `:keep-alive` означают, что подключение открыто, а новых событий пока нет.

~~~powershell
$personId = Read-Host "Candidate ID"
$url = "http://localhost:8080/api/candidates/$personId/events"
curl.exe -N "$url/stream"
~~~

В первом окне выполните две команды по очереди. Между командами дождитесь первого события.

~~~powershell
$reply = New-JobResource applications @{candidateId=$person.id; vacancyId=$job.id; letter='Hello'}
Invoke-RestMethod -Method Patch -Uri "$api/applications/$($reply.id)/review"
~~~

Во втором окне появятся события ApplicationSubmitted и ApplicationReviewed. Запомните значение id первого события, нажмите Ctrl+C и выполните

~~~powershell
Invoke-RestMethod $url | Format-Table
$cursor = Read-Host "First event ID"
curl.exe -N -H "Last-Event-ID: $cursor" "$url/stream"
~~~

После возобновления передаётся только второе событие. Для проверки ленты вакансии в первом окне выполните

~~~powershell
Invoke-RestMethod "$api/vacancies/$($job.id)/events" | Format-Table
Invoke-RestMethod "$api/vacancies/$($job.id)/stats"
~~~

## Что объяснить на защите

- Mono возвращает один список до 100 событий. Для следующей страницы передайте `?after=значение_seq` последней записи. Если событий нет, приходит пустой массив.
- Flux выдаёт несколько событий через одно HTTP-соединение. Сервер использует большую из позиций after и Last-Event-ID. Это номера записей журнала, а не идентификаторы откликов. Отрицательная позиция даёт 400, неизвестный объект — 404.
- JDBC и JPA блокируют вызывающий поток. EventFeed переносит JDBC-запросы на ограниченный пул boundedElastic. Ожидание между чтениями реализовано через repeatWhen и delayElements. Во время паузы соединение с базой не занято.
- Это периодическое чтение журнала PostgreSQL раз в секунду. Подписчик не подключается напрямую к Kafka. На каждого клиента приходится отдельная серия запросов. При большом числе подписчиков нагрузка возрастает.
- В Spring MVC задан тайм-аут 5 минут. Для продолжения после закрытия соединения используйте последний полученный id. Отмена проверена через StepVerifier, получение новых сообщений — с работающим брокером.
