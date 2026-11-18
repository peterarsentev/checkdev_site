## checkdev_site

### Проверка регистрации и входа с JWT API auth

Нужны Java 21, Maven и запущенный `auth` на `http://localhost:9900`. В корне `checkdev_site` выполните:

```powershell
mvn spring-boot:run
```

Откройте `http://localhost:8080/registration`, заполните имя, email, пароль и согласие на обработку данных. Site отправит JSON в `POST /registration` auth и перенаправит на вход. Введите те же email и пароль на `http://localhost:8080/login`. После входа откроется `/account` с именем, email и ID, полученными из `GET /user` auth.

Вход site вызывает `POST /login` auth. JWT хранится только в серверной HTTP-сессии site и передается в auth как Bearer; форма и cookie сессии относятся к site. Auth остается API без формы и сессии. При истекшем JWT нужно войти заново. Выход из site очищает его сессию.

Проверьте повторную регистрацию (сообщение о занятом email), неправильный пароль (ошибка входа), успешный вход и выход (страница `/account` снова перенаправляет на вход). Для этого сценария и открытия главной достаточно site и auth. Статистика generator с главной удалена; недоступность категорий и собеседований не приводит к ошибке всей страницы. Остальные разделы требуют соответствующие сервисы. Сервис уведомлений для регистрации не нужен.

Если auth работает по другому адресу, задайте `AUTH_URL`; порт site можно переопределить через `SERVER_PORT`. Тесты сценария: `mvn "-Dtest=LoginControllerTest,AuthServiceTest" test`.


### Описание проекта

`checkdev_site` — это **веб-интерфейс** и **gateway** всей экосистемы **CheckDev**.
Он предоставляет пользователям графический доступ к функционалу платформы:

* регистрация и авторизация,
* просмотр интервью, профилей, откликов и уведомлений,
* аналитика вакансий и экзаменов,
* взаимодействие с Telegram и внутренней системой уведомлений.

Сервис построен на **Spring Boot (MVC + WebClient)** и использует **Thymeleaf** (или аналогичный шаблонизатор) для серверной генерации HTML-страниц.
Он является **единым фронтендом** для всех backend-микросервисов CheckDev.


### Основные возможности

* **Единый UI** для всей платформы.
* **Интеграция со всеми микросервисами** через HTTP-клиенты с адресами из настроек.
* **Регистрация и вход** пользователей.
* **Просмотр и фильтрация интервью, категорий, тем, откликов.**
* **Работа с уведомлениями** и внутренними сообщениями.
* **Просмотр статистики вакансий.**
* **Загрузка и отображение изображений.**
* **Интеграция с Telegram через Notification-сервис.**


### Архитектура проекта

```
ru.checkdev.site/
├── SiteSrv.java                            # Главный класс (Spring Boot entry point)
├── configuration/
│   ├── InterceptorSite.java                # Перехватчики запросов (логирование, аутентификация)
│   ├── WebClientAuthConfig.java            # Конфигурация WebClient для Auth-сервиса
│   └── WebConfig.java                      # MVC и шаблоны (Thymeleaf, статика)
├── component/
│   └── FilterRequestParamsManager.java     # Менеджер параметров фильтрации
├── controller/                             # MVC и REST-контроллеры
│   ├── IndexController.java
│   ├── LoginController.java
│   ├── RegistrationController.java
│   ├── InterviewsController.java
│   ├── FeedbackController.java
│   ├── MessagesController.java
│   ├── ProfilesController.java
│   ├── CategoriesController.java
│   ├── TopicsController.java
│   ├── WisherController.java
│   ├── VacancyStatisticController.java
│   ├── NotificationController.java
│   └── rest/
│       ├── FilterRestController.java
│       ├── InterviewsRestController.java
│       ├── MessagesRestController.java
│       ├── PhotoRestController.java
│       └── TopicsRestController.java
├── domain/                                 # Доменные объекты UI-уровня
│   ├── Category.java
│   ├── Interview.java
│   ├── VacancyStatistic.java
│   ├── FilterProfile.java
│   └── VacancyURL.java
├── dto/                                    # DTO для микросервисов
│   ├── CategoryDTO.java
│   ├── InterviewDTO.java
│   ├── ProfileDTO.java
│   ├── WisherDTO.java
│   ├── FeedbackDTO.java
│   ├── NotificationDTO.java
│   ├── VacancyStatisticWithDates.java
│   └── ...
├── enums/
│   ├── InterviewMode.java
│   └── StatusInterview.java
├── service/                                # Бизнес-логика UI-клиента
│   ├── AuthService.java
│   ├── ServiceUriProvider.java
│   ├── FeedbackServiceWebClient.java
│   ├── WisherServiceWebClient.java
│   ├── NotificationService.java
│   ├── ProfilesService.java
│   ├── VacancyStatisticService.java
│   ├── WebClientAuthCall.java
│   ├── WebClientTopicCall.java
│   └── UriStoreService.java
└── util/                                   # Утилиты
    ├── MultipartFileImpl.java
    ├── RequestResponseTools.java
    ├── RestAuthCall.java
    └── RestPageImpl.java
```

### Технологический стек

| Компонент                  | Назначение                           |
| -------------------------- | ------------------------------------ |
| **Java 17+**               | Язык реализации                      |
| **Spring Boot**            | Основной фреймворк                   |
| **Spring MVC + Thymeleaf** | Отрисовка страниц                    |
| **Spring WebClient**       | REST-взаимодействие с микросервисами |
| **Spring Security**        | Аутентификация и авторизация         |
| **Liquibase**              | Миграции базы данных                 |
| **PostgreSQL**             | Основная БД                          |
| **Maven**                  | Система сборки                       |
| **Jenkins**                | CI/CD                                |
| **HTML / CSS / JS**        | Вёрстка фронтенда                    |

---

### Конфигурация приложения

Пример `src/main/resources/application.properties`:

```properties
spring.application.name=site
server.port=9015

spring.datasource.url=jdbc:postgresql://localhost:5432/checkdev_site
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.jpa.hibernate.ddl-auto=validate
spring.liquibase.change-log=classpath:db/db.changelog-master.xml


# Сервисы CheckDev
checkdev.auth.url=http://localhost:9010
checkdev.desc.url=http://localhost:9011
checkdev.generator.url=http://localhost:9012
checkdev.notification.url=http://localhost:9014
checkdev.mock.url=http://localhost:9013
```

---

### HTML-шаблоны

В каталоге `src/main/resources/templates` находятся страницы:

| Файл                | Назначение               |
| ------------------- | ------------------------ |
| `index.html`        | Главная страница         |
| `login.html`        | Страница входа           |
| `registration.html` | Регистрация пользователя |

Изображения (например, `person_mock.jpeg`) хранятся в `src/main/resources/img`.


### REST и MVC API

#### MVC-контроллеры

* `/login` — вход пользователя
* `/registration` — регистрация
* `/interviews` — просмотр интервью
* `/categories` — список категорий
* `/notifications` — уведомления
* `/feedback` — отзывы
* `/profile` — просмотр профиля

#### REST API

* `/api/interviews` — получение интервью (AJAX)
* `/api/topics` — темы и категории
* `/api/messages` — внутренние сообщения
* `/api/photos` — изображения профилей
* `/api/filters` — фильтры и параметры поиска

---

### Интеграция с микросервисами CheckDev

| Сервис                    | Порт | Назначение                |
| ------------------------- | ---- | ------------------------- |
| **checkdev_auth**         | 9010 | Авторизация, регистрация  |
| **checkdev_desc**         | 9011 | Категории и темы          |
| **checkdev_generator**    | 9012 | Вакансии и статистика     |
| **checkdev_mock**         | 9013 | Заглушка для тестирования |
| **checkdev_notification** | 9014 | Уведомления и Telegram    |

Все взаимодействия выполняются через `ServiceUriProvider` и `WebClient`.


### Как запустить проект локально

#### 1. Сборка

```bash
mvn clean package
```

#### 2. Запуск

```bash
java -jar target/checkdev_site-0.0.1-SNAPSHOT.jar
```

или:

```bash
mvn spring-boot:run
```

#### 3. Доступ

После запуска интерфейс доступен по адресу:
[http://localhost:9015](http://localhost:9015)


### Dockerfile (пример)

```dockerfile
FROM openjdk:17-jdk-slim
WORKDIR /app
COPY target/checkdev_site-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 9015
ENTRYPOINT ["java", "-jar", "app.jar"]
```

Сборка:

```bash
docker build -t checkdev-site .
```

Запуск:

```bash
docker run -p 9015:9015 checkdev-site
```


### Jenkins (CI/CD)

`Jenkinsfile` реализует типовой pipeline:

1. **Build** — сборка через Maven
2. **Test** — прогон юнит-тестов
3. **Package** — создание артефакта
4. **Deploy** — публикация (в Docker или Kubernetes)