package api.spec;

import configs.Config;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import api.models.AuthConstants;
import api.models.LoginUserRequest;
import org.apache.http.HttpHeaders;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RequestSpecs {
    // кеш заголовков общий для всех потоков, поэтому потокобезопасная карта
    private static final Map<String, String> authHeaders = new ConcurrentHashMap<>(Map.of(AuthConstants.ADMIN_USERNAME, AuthConstants.ADMIN_AUTH_HEADER));

    private RequestSpecs(){}
    private static RequestSpecBuilder defaultRequestBuilder(){
        return new RequestSpecBuilder()
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .addFilters(List.of(new RequestLoggingFilter(),
                        new ResponseLoggingFilter()))
                .setBaseUri(Config.getProperty(Config.SERVER) + Config.getProperty(Config.API_VERSION));
    }
    public static RequestSpecification unauthenticSpec(){
        return  defaultRequestBuilder().build();
    }
    public static RequestSpecification adminSpec(){
        return  defaultRequestBuilder()
                .addHeader(HttpHeaders.AUTHORIZATION, AuthConstants.ADMIN_AUTH_HEADER)
                .build();
    }
    public static RequestSpecification authAsUser(String username, String password){

        return defaultRequestBuilder()
                .addHeader(HttpHeaders.AUTHORIZATION, getUserAuthHeader(username,password)).build();
    }
    public static String getUserAuthHeader(String username, String password) {
        return authHeaders.computeIfAbsent(username, name -> login(name, password));
    }

    private static String login(String username, String password) {
        return new CrudRequester(
                RequestSpecs.unauthenticSpec(),
                Endpoint.LOGIN,
                ResponseSpecs.requestResponseOK())
                .post(LoginUserRequest.builder().username(username).password(password).build())
                .extract()
                .header(HttpHeaders.AUTHORIZATION);
    }
}
