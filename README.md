# РИП · Платформа поиска вакансий

**Учебная пара** — Чикина Алина и Кулагина Варвара.

Вариант 13. Серверное приложение на Java 21 и Spring Boot. Каталог хранит компании и вакансии. Второй модуль регистрирует кандидатов, принимает отклики и передаёт события в каталог. В main находится итоговая версия всех пяти лабораторных.

## Лабораторные работы

| ЛР | Материал для защиты | Версия после работы |
|---|---|---|
| 1 | [REST API, DTO, проверка правил](docs/ЛР1_Чикина_Кулагина.md) | [ЛР 1](https://github.com/volchok77/RIP-JobSearch/tree/233bb362c3893ab7656170eae4e207233b7a1bc6) |
| 2 | [PostgreSQL, JPA, транзакции](docs/02-postgres.md) | [ЛР 2](https://github.com/volchok77/RIP-JobSearch/tree/1b40b53ad8a27c3e0ffcf3d90ed6f7dbbe383e4a) |
| 3 | [Redis, Cache-aside и TTL](docs/03-redis.md) | [ЛР 3](https://github.com/volchok77/RIP-JobSearch/tree/00b3c9df49bcdf1f9268de80d05c003117935c7e) |
| 4 | [Kafka, повторная доставка и статистика](docs/04-kafka.md) | [ЛР 4](https://github.com/volchok77/RIP-JobSearch/tree/5b715fafbb87ede30ca72f588be862eb20c08c0b) |
| 5 | [Project Reactor, Mono, Flux и SSE](docs/05-reactor.md) | [ЛР 5](https://github.com/volchok77/RIP-JobSearch/tree/main) |

## Запуск в Windows

Установите Git, JDK 21 и Docker Desktop с Linux-контейнерами. Запустите Docker Desktop. В PowerShell выполните первые две команды только для новой копии проекта. Если репозиторий уже скачан, открывайте терминал в папке с pom.xml и обновите main. Первый запуск требует интернета.

~~~powershell
git clone https://github.com/volchok77/RIP-JobSearch.git
cd RIP-JobSearch
java -version
docker compose up -d --wait
docker compose ps
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
~~~

Порты на компьютере — 5432 для PostgreSQL, 6379 для Redis, 9092 для Kafka и 8080 для HTTP. Для остановки приложения нажмите Ctrl+C, затем выполните `docker compose down`. PostgreSQL и Kafka сохраняют данные в именованных томах. Модуль авторизации не предусмотрен. Используйте учебные данные, поскольку тесты добавляют записи в настроенную БД.

В Linux используйте ./mvnw. Для остановки нажмите Ctrl+C.
Проверка в браузере — http://localhost:8080/api/vacancies. В пустой базе до добавления вакансий ответ будет [].
У приложения нет графического интерфейса.

## Каталог

Контроллер принимает DTO и проверяет поля. Сервис проверяет бизнес-правила.
Репозиторий хранит записи. ApiErrors формирует ответы об ошибках.

| Метод | Путь | Назначение |
|---|---|---|
| POST, GET | /api/companies | Создание и список компаний |
| DELETE | /api/companies/{id} | Удаление компании без вакансий |
| POST, GET | /api/vacancies | Создание и поиск по названию и статусу |
| GET, PUT | /api/vacancies/{id} | Чтение и полная замена вакансии |

Пример поиска — GET /api/vacancies?q=java&status=ACTIVE. Для закрытия передайте в PUT все поля со статусом CLOSED.

## Кандидаты и отклики

| Метод | Путь | Назначение |
|---|---|---|
| POST | /api/candidates | Регистрация кандидата |
| POST | /api/applications | Отклик на активную вакансию |
| GET | /api/applications/{id} | Просмотр отклика |
| GET | /api/candidates/{id}/applications | История откликов |
| PATCH | /api/applications/{id}/review | Отметка о рассмотрении |

## Демонстрация

Оставьте сервер запущенным. Во втором окне PowerShell из той же папки выполните
`powershell -NoProfile -ExecutionPolicy RemoteSigned -File .\demo.ps1`.
Если Windows блокирует скачанный сценарий, откройте его в редакторе и выполните команды по очереди в PowerShell.

Сценарий выводит вакансию, отклик SUBMITTED и его состояние REVIEWED, закрывает вакансию и проверяет отказ второму кандидату.
Ответ 409 в конце ожидаем. Повторный отклик одного кандидата также даёт 409.
Неверный формат полей даёт 400, неизвестный идентификатор — 404.
Создание возвращает 201, чтение и изменение — 200, удаление — 204.


## Проверка после демонстрации

После demo.ps1 скопируйте ID вакансии. Kafka доставляет сообщения асинхронно. Если статистика ещё не обновилась, повторите запрос через несколько секунд.

~~~powershell
$id = Read-Host "ID вакансии"
Invoke-RestMethod "http://localhost:8080/api/vacancies/$id/stats"
Invoke-RestMethod "http://localhost:8080/api/vacancies/$id/events" | Format-Table
~~~

Для одной демонстрации ожидаются один поданный и один рассмотренный отклик. Пошаговая проверка подписки и возобновления с Last-Event-ID приведена в [инструкции ЛР 5](docs/05-reactor.md).
