# API-автотесты тестового приложения

Проект содержит API-автотесты для Spring Boot-приложения из тестового задания.

## Стек

- Java 17
- Maven Wrapper
- JUnit 5
- REST Assured
- WireMock
- Allure

## Покрытие

Проверяются следующие сценарии:

- успешный вход пользователя;
- успешное действие после входа;
- запрет действия без входа;
- успешный выход и запрет действия после выхода;
- выход с неизвестным токеном;
- ошибки внешних сервисов `/auth` и `/doAction`;
- неверный и отсутствующий API-ключ;
- некорректный и отсутствующий `token`;
- неизвестный и отсутствующий `action`.

## Запуск тестируемого приложения

Скачайте JAR из задания и запустите его в отдельном терминале:

```bash
java -Dsecret=qazWSXedc -Dmock=http://localhost:8888/ \
  -jar /путь/к/internal-0.0.1-SNAPSHOT.jar
```

Дождитесь сообщения о запуске Tomcat на порту `8080`.

WireMock запускается автоматически вместе с тестами на порту `8888`.

## Запуск тестов

Во втором терминале из корня проекта выполните:

```bash
./mvnw test
```

## Allure-отчёт

После выполнения тестов:

```bash
./mvnw allure:serve
```

Команда откроет локальный HTML-отчёт с результатами, названиями тестов и шагами проверок.

## Структура проекта

```text
src/test/java
├── ru.anastasia.aqa
│   └── SessionEndpointTest.java
├── ru.anastasia.aqa.requests
│   └── EndpointRequests.java
└── ru.anastasia.aqa.helpers
    └── TokenHelper.java

src/test/resources
└── allure.properties
```