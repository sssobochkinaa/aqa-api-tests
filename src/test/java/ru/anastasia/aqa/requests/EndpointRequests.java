package ru.anastasia.aqa.requests;

import io.qameta.allure.Step;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

public final class EndpointRequests {

    private static final String API_KEY = "qazWSXedc";

    private EndpointRequests() {
        throw new IllegalStateException("Utility class");
    }

    public static Response sendEndpointRequest(String token, String action) {
        return sendEndpointRequest(token, action, API_KEY);
    }

    @Step("Отправить POST-запрос /endpoint с действием {action}")
    public static Response sendEndpointRequest(String token, String action, String apiKey) {
        return given()
                .baseUri("http://localhost")
                .port(8080)
                .contentType(ContentType.URLENC)
                .accept(ContentType.JSON)
                .header("X-Api-Key", apiKey)
                .formParam("token", token)
                .formParam("action", action)
                .when()
                .post("/endpoint")
                .then()
                .extract()
                .response();
    }

    @Step("Отправить POST-запрос /endpoint без API-ключа")
    public static Response sendEndpointRequestWithoutApiKey(String token, String action) {
        return given()
                .baseUri("http://localhost")
                .port(8080)
                .contentType(ContentType.URLENC)
                .accept(ContentType.JSON)
                .formParam("token", token)
                .formParam("action", action)
                .when()
                .post("/endpoint")
                .then()
                .extract()
                .response();
    }

    @Step("Отправить POST-запрос /endpoint без токена")
    public static Response sendEndpointRequestWithoutToken(String action) {
        return given()
                .baseUri("http://localhost")
                .port(8080)
                .contentType(ContentType.URLENC)
                .accept(ContentType.JSON)
                .header("X-Api-Key", API_KEY)
                .formParam("action", action)
                .when()
                .post("/endpoint")
                .then()
                .extract()
                .response();
    }

    @Step("Отправить POST-запрос /endpoint без действия")
    public static Response sendEndpointRequestWithoutAction(String token) {
        return given()
                .baseUri("http://localhost")
                .port(8080)
                .contentType(ContentType.URLENC)
                .accept(ContentType.JSON)
                .header("X-Api-Key", API_KEY)
                .formParam("token", token)
                .when()
                .post("/endpoint")
                .then()
                .extract()
                .response();
    }
}