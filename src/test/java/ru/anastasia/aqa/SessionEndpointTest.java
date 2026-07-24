package ru.anastasia.aqa;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.qameta.allure.Allure;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Owner;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static ru.anastasia.aqa.helpers.TokenHelper.generateToken;
import static ru.anastasia.aqa.requests.EndpointRequests.*;

@Epic("Тестовое задание - API")
@Feature("Управление пользовательской сессией")
@Owner("Анастасия")
class SessionEndpointTest {

    private static final String UNKNOWN_TOKEN = "0123456789ABCDEF0123456789ABCDEF";

    private static WireMockServer wireMock;

    @BeforeAll
    static void startMockServer() {
        wireMock = new WireMockServer(wireMockConfig().port(8888));
        wireMock.start();
    }

    @AfterAll
    static void stopMockServer() {
        wireMock.stop();
    }

    @Test
    @Story("Завершение сессии")
    @DisplayName("Выход с неизвестным токеном возвращает понятную ошибку")
    void logoutWithUnknownTokenReturnsError() {
        Response response = sendEndpointRequest(UNKNOWN_TOKEN, "LOGOUT");

        Allure.step("Проверить HTTP-статус 403", () ->
                assertEquals(403, response.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить признак ошибки в ответе", () ->
                assertEquals("ERROR", response.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить, что ошибка содержит переданный токен", () -> {
            String message = response.jsonPath().getString("message");

            assertTrue(message.contains(UNKNOWN_TOKEN),
                    "Сообщение об ошибке не содержит переданный токен");
        });
    }

    @Test
    @Story("Аутентификация")
    @DisplayName("Успешный вход сохраняет токен и возвращает OK")
    void loginWithSuccessfulExternalAuthenticationReturnsOk() {
        String loginToken = generateToken();

        wireMock.stubFor(post(urlPathEqualTo("/auth"))
                .withRequestBody(equalTo("token=" + loginToken))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("Любое тело ответа")));

        Response response = sendEndpointRequest(loginToken, "LOGIN");

        Allure.step("Проверить HTTP-статус 200", () ->
                assertEquals(200, response.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить успешный результат аутентификации", () ->
                assertEquals("OK", response.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить отправку запроса на внешний сервис /auth", () ->
                wireMock.verify(postRequestedFor(urlPathEqualTo("/auth"))
                        .withRequestBody(equalTo("token=" + loginToken))));
    }

    @Test
    @Story("Выполнение действия")
    @DisplayName("Действие после успешного входа возвращает OK")
    void actionAfterSuccessfulLoginReturnsOk() {
        String actionToken = generateToken();

        wireMock.stubFor(post(urlPathEqualTo("/auth"))
                .withRequestBody(equalTo("token=" + actionToken))
                .willReturn(aResponse().withStatus(200)));

        wireMock.stubFor(post(urlPathEqualTo("/doAction"))
                .withRequestBody(equalTo("token=" + actionToken))
                .willReturn(aResponse().withStatus(200)));

        Response loginResponse = sendEndpointRequest(actionToken, "LOGIN");

        Allure.step("Проверить успешный вход перед выполнением действия", () -> {
            assertEquals(200, loginResponse.statusCode(), "Вход завершился с ошибкой");
            assertEquals("OK", loginResponse.jsonPath().getString("result"),
                    "Вход не вернул успешный результат");
        });

        Response actionResponse = sendEndpointRequest(actionToken, "ACTION");

        Allure.step("Проверить HTTP-статус 200 при выполнении действия", () ->
                assertEquals(200, actionResponse.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить успешный результат действия", () ->
                assertEquals("OK", actionResponse.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить отправку запроса на внешний сервис /doAction", () ->
                wireMock.verify(postRequestedFor(urlPathEqualTo("/doAction"))
                        .withRequestBody(equalTo("token=" + actionToken))));
    }

    @Test
    @Story("Выполнение действия")
    @DisplayName("Действие без успешного входа возвращает ошибку")
    void actionWithoutSuccessfulLoginReturnsError() {
        String tokenWithoutSession = generateToken();

        Response response = sendEndpointRequest(tokenWithoutSession, "ACTION");

        Allure.step("Проверить HTTP-статус 403", () ->
                assertEquals(403, response.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить признак ошибки в ответе", () ->
                assertEquals("ERROR", response.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить, что ошибка содержит переданный токен", () -> {
            String message = response.jsonPath().getString("message");

            assertTrue(message.contains(tokenWithoutSession),
                    "Сообщение об ошибке не содержит переданный токен");
        });

        Allure.step("Проверить, что запрос /doAction не был отправлен", () ->
                wireMock.verify(0, postRequestedFor(urlPathEqualTo("/doAction"))
                        .withRequestBody(equalTo("token=" + tokenWithoutSession))));
    }

    @Test
    @Story("Завершение сессии")
    @DisplayName("После выхода действие с тем же токеном недоступно")
    void logoutAfterSuccessfulLoginRemovesSession() {
        String sessionToken = generateToken();

        wireMock.stubFor(post(urlPathEqualTo("/auth"))
                .withRequestBody(equalTo("token=" + sessionToken))
                .willReturn(aResponse().withStatus(200)));

        Response loginResponse = sendEndpointRequest(sessionToken, "LOGIN");

        Allure.step("Проверить успешный вход", () -> {
            assertEquals(200, loginResponse.statusCode(), "Вход завершился с ошибкой");
            assertEquals("OK", loginResponse.jsonPath().getString("result"),
                    "Вход не вернул успешный результат");
        });

        Response logoutResponse = sendEndpointRequest(sessionToken, "LOGOUT");

        Allure.step("Проверить успешное завершение сессии", () -> {
            assertEquals(200, logoutResponse.statusCode(), "Выход завершился с ошибкой");
            assertEquals("OK", logoutResponse.jsonPath().getString("result"),
                    "Выход не вернул успешный результат");
        });

        Response actionResponse = sendEndpointRequest(sessionToken, "ACTION");

        Allure.step("Проверить запрет действия после выхода", () -> {
            assertEquals(403, actionResponse.statusCode(), "Действие должно быть запрещено");
            assertEquals("ERROR", actionResponse.jsonPath().getString("result"),
                    "Поле result имеет неверное значение");
        });

        Allure.step("Проверить, что запрос /doAction не был отправлен", () ->
                wireMock.verify(0, postRequestedFor(urlPathEqualTo("/doAction"))
                        .withRequestBody(equalTo("token=" + sessionToken))));
    }

    @Test
    @Story("Валидация входных данных")
    @DisplayName("Некорректный токен возвращает ошибку валидации")
    void invalidTokenReturnsValidationError() {
        Response response = sendEndpointRequest("INVALID_TOKEN", "LOGOUT");

        Allure.step("Проверить HTTP-статус 400", () ->
                assertEquals(400, response.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить признак ошибки в ответе", () ->
                assertEquals("ERROR", response.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить, что ответ содержит сообщение о поле token", () -> {
            String message = response.jsonPath().getString("message");

            assertTrue(message.contains("token"),
                    "Сообщение об ошибке не содержит название невалидного поля");
        });
    }

    @Test
    @Story("Авторизация API")
    @DisplayName("Неверный API-ключ возвращает ошибку авторизации")
    void invalidApiKeyReturnsUnauthorizedError() {
        Response response = sendEndpointRequest(
                generateToken(),
                "LOGOUT",
                "wrong-key");

        Allure.step("Проверить HTTP-статус 401", () ->
                assertEquals(401, response.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить признак ошибки в ответе", () ->
                assertEquals("ERROR", response.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить сообщение о неверном API-ключе", () ->
                assertEquals("Missing or invalid API Key", response.jsonPath().getString("message"),
                        "Текст сообщения об ошибке отличается от ожидаемого"));
    }

    @Test
    @Story("Аутентификация")
    @DisplayName("Ошибка внешней аутентификации не создаёт пользовательскую сессию")
    void failedExternalAuthenticationDoesNotCreateSession() {
        String token = generateToken();

        wireMock.stubFor(post(urlPathEqualTo("/auth"))
                .withRequestBody(equalTo("token=" + token))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Техническая ошибка внешнего сервиса")));

        Response loginResponse = sendEndpointRequest(token, "LOGIN");

        Allure.step("Проверить, что вход завершился ошибкой", () -> {
            assertTrue(loginResponse.statusCode() >= 400,
                    "Вход с ошибкой внешнего сервиса не должен быть успешным");
            assertEquals("ERROR", loginResponse.jsonPath().getString("result"),
                    "Поле result должно содержать ERROR");
        });

        Response actionResponse = sendEndpointRequest(token, "ACTION");

        Allure.step("Проверить, что токен не получил доступ к действию", () -> {
            assertEquals(403, actionResponse.statusCode(), "Действие должно быть запрещено");
            assertEquals("ERROR", actionResponse.jsonPath().getString("result"),
                    "Поле result должно содержать ERROR");
        });

        Allure.step("Проверить, что запрос /doAction не был отправлен", () ->
                wireMock.verify(0, postRequestedFor(urlPathEqualTo("/doAction"))
                        .withRequestBody(equalTo("token=" + token))));
    }

    @Test
    @Story("Выполнение действия")
    @DisplayName("Ошибка внешнего действия возвращается клиенту как ошибка")
    void failedExternalActionReturnsError() {
        String token = generateToken();

        wireMock.stubFor(post(urlPathEqualTo("/auth"))
                .withRequestBody(equalTo("token=" + token))
                .willReturn(aResponse().withStatus(200)));

        wireMock.stubFor(post(urlPathEqualTo("/doAction"))
                .withRequestBody(equalTo("token=" + token))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Техническая ошибка внешнего сервиса")));

        Response loginResponse = sendEndpointRequest(token, "LOGIN");

        Allure.step("Проверить успешный вход", () ->
                assertEquals(200, loginResponse.statusCode(), "Вход завершился с ошибкой"));

        Response actionResponse = sendEndpointRequest(token, "ACTION");

        Allure.step("Проверить, что действие завершилось ошибкой", () -> {
            assertTrue(actionResponse.statusCode() >= 400,
                    "Действие с ошибкой внешнего сервиса не должно быть успешным");
            assertEquals("ERROR", actionResponse.jsonPath().getString("result"),
                    "Поле result должно содержать ERROR");
        });

        Allure.step("Проверить отправку запроса на внешний сервис /doAction", () ->
                wireMock.verify(postRequestedFor(urlPathEqualTo("/doAction"))
                        .withRequestBody(equalTo("token=" + token))));
    }

    @Test
    @Story("Валидация входных данных")
    @DisplayName("Неизвестное действие возвращает ошибку валидации")
    void unknownActionReturnsValidationError() {
        Response response = sendEndpointRequest(generateToken(), "UNKNOWN");

        Allure.step("Проверить HTTP-статус 400", () ->
                assertEquals(400, response.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить признак ошибки в ответе", () ->
                assertEquals("ERROR", response.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить, что ответ содержит сообщение о поле action", () -> {
            String message = response.jsonPath().getString("message");

            assertTrue(message.contains("action"),
                    "Сообщение об ошибке не содержит название невалидного поля");
        });
    }

    @Test
    @Story("Авторизация API")
    @DisplayName("Отсутствующий API-ключ возвращает ошибку авторизации")
    void missingApiKeyReturnsUnauthorizedError() {
        String token = generateToken();

        Response response = sendEndpointRequestWithoutApiKey(token, "LOGIN");

        Allure.step("Проверить HTTP-статус 401", () ->
                assertEquals(401, response.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить признак ошибки в ответе", () ->
                assertEquals("ERROR", response.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить сообщение об отсутствии API-ключа", () ->
                assertEquals("Missing or invalid API Key", response.jsonPath().getString("message"),
                        "Текст сообщения об ошибке отличается от ожидаемого"));

        Allure.step("Проверить, что запрос /auth не был отправлен", () ->
                wireMock.verify(0, postRequestedFor(urlPathEqualTo("/auth"))
                        .withRequestBody(equalTo("token=" + token))));
    }

    @Test
    @Story("Валидация входных данных")
    @DisplayName("Отсутствующий токен возвращает ошибку валидации")
    void missingTokenReturnsValidationError() {
        Response response = sendEndpointRequestWithoutToken("LOGOUT");

        Allure.step("Проверить HTTP-статус 400", () ->
                assertEquals(400, response.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить признак ошибки в ответе", () ->
                assertEquals("ERROR", response.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить, что ответ содержит сообщение о поле token", () -> {
            String message = response.jsonPath().getString("message");

            assertTrue(message.contains("token"),
                    "Сообщение об ошибке не содержит название обязательного поля");
        });
    }

    @Test
    @Story("Валидация входных данных")
    @DisplayName("Отсутствующее действие возвращает ошибку валидации")
    void missingActionReturnsValidationError() {
        Response response = sendEndpointRequestWithoutAction(generateToken());

        Allure.step("Проверить HTTP-статус 400", () ->
                assertEquals(400, response.statusCode(), "Получен неверный HTTP-статус"));

        Allure.step("Проверить признак ошибки в ответе", () ->
                assertEquals("ERROR", response.jsonPath().getString("result"),
                        "Поле result имеет неверное значение"));

        Allure.step("Проверить, что ответ содержит сообщение о поле action", () -> {
            String message = response.jsonPath().getString("message");

            assertTrue(message.contains("action"),
                    "Сообщение об ошибке не содержит название обязательного поля");
        });
    }
}