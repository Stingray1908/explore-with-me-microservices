
ExploreWithMe — дипломный проект: переход к микросервисной архитектуре и рекомендательная система
ExploreWithMe — сервис афиши мероприятий. В рамках дипломной работы проект был модернизирован: выполнен переход от монолита к микросервисной архитектуре, внедрена облачная инфраструктура (Spring Cloud), реализована рекомендательная система на базе Apache Kafka и gRPC.

Проект решает ключевые проблемы масштабирования и аналитики, заявленные в ТЗ: рост нагрузки, ограниченность аналитической системы, необходимость быстрого запуска и обновления приложения в облачной среде.

Оглавление
Архитектура и стек технологий
Архитектурный стиль: микросервисная архитектура с централизованным API Gateway, Service Discovery, Config Server.
Облачная готовность: конфигурация через Spring Cloud Config, регистрация сервисов в Eureka, декларативные маршруты в Gateway, запуск через Docker Compose.

Стек:

Java 17 / Spring Boot 3.3.2, Spring 6.1.11
Spring Cloud (Config Server, Eureka, Gateway, OpenFeign, Circuit Breaker)
Apache Kafka для потоковой обработки данных
gRPC + Avro для межсервисного взаимодействия в рекомендательной системе
PostgreSQL (основная БД), H2 (тесты)
Docker, Docker Compose
JUnit, MockMvc, Mockito, Testcontainers
Этапы реализации
Этап 1. Подготовка к облачным средам
Внедрены инфраструктурные компоненты:

Spring Cloud Config Server — централизованное хранение и управление конфигурациями.
Spring Cloud Eureka — Service Discovery для динамического обнаружения сервисов.
Spring Cloud Gateway — единая точка входа, маршрутизация, CORS, Retry.
Выполнена реорганизация структуры проекта:

infra — группирующий модуль для инфраструктурных сервисов (config-server, discovery-server, gateway-server).
core — группирующий модуль для бизнес-сервисов (event-service, comment-service, request-service, user-service и др.).
Этап 2. Разбиение на микросервисы
Монолит был декомпозирован по функциональным границам:

event-service — управление событиями, подборками, категориями, рейтингами.
comment-service — комментарии и модерация.
request-service — заявки на участие, статусы, подтверждения.
user-service — администрирование пользователей.
Межсервисное взаимодействие реализовано через OpenFeign с интеграцией в Eureka. Конфигурация — через Config Server.

Этап 3. Рекомендательная система
Реализована потоковая рекомендательная система из трёх сервисов:

Collector — принимает действия пользователей через gRPC, пишет в Kafka (stats.user-actions.v1).
Aggregator — читает из Kafka, рассчитывает косинусное сходство мероприятий, пишет в stats.events-similarity.v1.
Analyzer — обновляет БД, предоставляет рекомендации через gRPC API.
В core-сервисах (event-service, request-service) внедрены gRPC-клиенты для отправки событий и получения рекомендаций.

Инфраструктура (Этап 1)
Spring Cloud Gateway
API Gateway — единая граница безопасности и отказоустойчивости.

Ключевые возможности:

CORS — настроен для фронтендов на localhost:3000, 5173, 8443.
Retry — для GET-запросов к критическим эндпоинтам (комментарии, события, заявки) настроен повтор до 2 раз при 502/503/504 с экспоненциальной задержкой (100–500 мс).
Маршрутизация и балансировка — все запросы проксируются через lb://service-name (Eureka).
Пример конфигурации (фрагмент):

yaml
spring:
  cloud:
    gateway:
      globalcors:
        add-to-simple-url-handler-mapping: true
        cors-configurations:
          '[/**]':
            allowed-origins:
              - http://localhost:3000
              - http://localhost:5173
              - http://localhost:8443
            allowed-methods: [GET, POST, PUT, PATCH, DELETE, OPTIONS]
            allowed-headers: ['*']
            exposed-headers: [Location]
            allow-credentials: true
            max-age: 3600
      routes:
        - id: EVENT-PUBLIC-Reader
          uri: lb://event-service
          predicates:
            - Path=/events/**
          filters:
            - name: Retry
              args:
                retries: 2
                statuses: [BAD_GATEWAY, SERVICE_UNAVAILABLE, GATEWAY_TIMEOUT]
                methods: [GET]
                backoff:
                  firstBackoff: 100ms
                  maxBackoff: 500ms
Полный список маршрутов — в application.yml модуля gateway-server.

Микросервисы и межсервисное взаимодействие (Этап 2)
Выделение микросервисов
Границы сервисов определены по функциональным доменам:

Сервис	Домен	Ключевые API
event-service	События, категории, подборки, рейтинги	/events/**, /categories/**, /compilations/**, /admin/events/**
comment-service	Комментарии и модерация	/admin/comments/**, /users/{userId}/events/{eventId}/comments/**
request-service	Заявки на участие	/users/{userId}/requests/**, /users/{userId}/events/{eventId}/requests/**
user-service	Администрирование пользователей	/admin/users/**
Межсервисные вызовы
Для синхронного взаимодействия используется OpenFeign:

Пример Feign-клиента (для вызова user-service из другого сервиса):
java
@FeignClient(name = "user-service")
public interface UserAdminFeign {
    @GetMapping("/admin/users/{userId}")
    UserShortDto getById(@PathVariable @Positive Long userId);

    @PostMapping("/admin/users")
    UserDto createUser(@RequestBody NewUserRequest request);
}
Сервисы регистрируются в Eureka и получают конфигурацию из Config Server.

Рекомендательная система (Этап 3)
Потоковая обработка данных
Действия пользователей (просмотр, лайк, регистрация) отправляются в Kafka через сервис Collector:

Топик: stats.user-actions.v1
Формат: Avro (UserActionAvro)
Источник событий: gRPC (CollectUserAction)
Расчёт сходства и рекомендаций
Aggregator читает stats.user-actions.v1, пересчитывает косинусное сходство между мероприятиями, пишет результаты в stats.events-similarity.v1.
Analyzer обновляет БД на основе входящих сообщений, предоставляет рекомендации через gRPC:
GetRecommendationsForUser — персонализированные рекомендации.
GetSimilarEvents — похожие мероприятия.
Интеграция в core-сервисы
event-service: при запросе GET /events/{id} отправляется событие просмотра; при запросе PUT /events/{eventId}/like — событие лайка.
request-service: при создании заявки отправляется событие регистрации.
Рекомендации запрашиваются через gRPC-клиент Analyzer.
API и маршруты
API доступен через Gateway на порту 8080. Примеры маршрутов:

Путь	Сервис	Тип	Описание
/events/**	event-service	Public	Публичный каталог событий
/admin/events/**	event-service	Admin	Администрирование событий
/comments/**	comment-service	Private/Admin	Комментарии и модерация
/users/{userId}/requests/**	request-service	Private	Заявки пользователя
/categories/**	event-service	Public	Категории и подборки
/recommendations	event-service (через Analyzer)	Private	Рекомендации для пользователя
Контроллеры используют стандартные HTTP-методы и возвращают DTO. Примеры:

AdminCommentController — управление комментариями (GET, PATCH, DELETE) в админ-зоне.
PrivateCommentController — CRUD комментариев от лица пользователя.
RequestPrivateController — получение и обновление заявок.
UserAdminController — создание, получение и удаление пользователей (админ-API).
Безопасность и правила доступа
Gateway выступает единой security-границей:

Публичные эндпоинты — доступны без авторизации (например, /events/**).
Приватные эндпоинты — требуют авторизации (JWT/Basic Auth — в зависимости от конфигурации).
Админ-эндпоинты — доступ только для пользователей с ролью ADMIN.
Матрица доступа и правила маршрутизации описаны в application.yml. Для браузерного UI настроен CORS.

Отказоустойчивость и устойчивость к сбоям
Для повышения надёжности реализованы:

Retry в Gateway — повтор запросов при временных сбоях (502, 503, 504).
Service Discovery (Eureka) — автоматическое обнаружение экземпляров сервисов, балансировка нагрузки.
Централизованная конфигурация — быстрое обновление настроек без перезапуска сервисов.
Для дополнительной защиты от каскадных отказов планируется внедрение Resilience4j Circuit Breaker (в рамках учебных задач).

Тестирование
Проект содержит:

Unit-тесты (JUnit, Mockito) для сервисов и контроллеров.
Интеграционные тесты (Spring Boot Test, MockMvc) для проверки API.
Тесты отказоустойчивости — сценарии с остановкой отдельных сервисов и проверкой поведения Gateway (Retry).
Postman-коллекции — набор запросов для ручного тестирования API.
Примеры тестовых сценариев:

Отправить запрос к публичному эндпоинту /events через Gateway.
Остановить event-service, повторить запрос — Gateway выполнит повторные попытки.
Проверить CORS: запрос из браузера к /events не должен блокироваться.
Запуск проекта
Проект запускается через Docker Compose, который поднимает:

PostgreSQL
Apache Kafka + Zookeeper
Eureka Server
Config Server
Gateway
Микросервисы (event-service, comment-service, request-service, user-service)
Рекомендательные сервисы (Collector, Aggregator, Analyzer)
Команда для запуска:

bash
docker compose up -d
После запуска сервисы автоматически регистрируются в Eureka и подтягивают конфигурацию из Config Server. API доступно по адресу http://localhost:8080.

Как вносить изменения и участвовать в проекте
Проект разбит на этапы, каждый из которых реализован в отдельной ветке:

spring-cloud — инфраструктура (Config, Eureka, Gateway).
microservices — микросервисы и межсервисное взаимодействие.
recommendations — рекомендательная система.
Порядок работы:

Создайте ветку от main для новой задачи.
Внесите изменения, добавьте тесты.
Соберите и протестируйте локально.
Создайте Pull Request в main.
Пройдите ревью и объедините изменения.

docker rm -f mainServ
docker rm -f statsServ
docker rm -f commentServ
docker rm -f requestServ
docker rm -f eventServ
docker rm -f userServ

docker run -d --name mainServ -e POSTGRES_DB=ewm_db -e POSTGRES_USER=dbuser -e POSTGRES_PASSWORD=12345 -p 5430:5432 --restart unless-stopped postgres:15-alpine
docker run -d --name statsServ -e POSTGRES_DB=stats_db -e POSTGRES_USER=dbuser -e POSTGRES_PASSWORD=12345 -p 5431:5432 --restart unless-stopped postgres:15-alpine
docker run -d --name commentServ -e POSTGRES_DB=postgres -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=password -p 5432:5432 --restart unless-stopped postgres:15-alpine
docker run -d --name requestServ -e POSTGRES_DB=postgres -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=password -p 5433:5432 --restart unless-stopped postgres:15-alpine
docker run -d --name eventServ -e POSTGRES_DB=event_db -e POSTGRES_USER=dbuser -e POSTGRES_PASSWORD=12345 -p 5434:5432 --restart unless-stopped postgres:15-alpine
docker run -d --name userServ -e POSTGRES_DB=user_db -e POSTGRES_USER=dbuser -e POSTGRES_PASSWORD=12345 -p 5435:5432 --restart unless-stopped postgres:15-alpine


script для запуска локальных тестов
java -jar tester-0.0.1.jar --tester.execution.mode=ANALYZE --tester.execution.output.file-path=./report.txt


















