package api.requests.steps;

import api.generators.RandomModelGenerator;
import io.restassured.specification.RequestSpecification;
import io.restassured.common.mapper.TypeRef;
import api.models.CreateUserRequest;
import api.models.ErrorMessage;
import api.models.JsonField;
import api.models.CreateUserResponse;
import api.models.UserRole;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.requesters.CrudRequester;
import api.requests.skelethon.requesters.ValidatedCrudRequesters;
import api.spec.RequestSpecs;
import api.spec.ResponseSpecs;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;


public class AdminSteps {

    // создаёт пользователя (роль USER) со случайными данными и возвращает запрос, по которому он создан:
    public static CreateUserRequest createUser() {
        CreateUserRequest request = RandomModelGenerator.generate(CreateUserRequest.class);
        // шаги UserSteps работают от имени обычного пользователя, поэтому роль всегда USER
        request.setRole(UserRole.USER.name());
        createUser(request);
        return request;
    }

    // создаёт пользователя по готовому запросу, ждёт 201 и возвращает ответ
    public static CreateUserResponse createUser(CreateUserRequest request) {
        return new ValidatedCrudRequesters<CreateUserResponse>(
                RequestSpecs.adminSpec(),
                Endpoint.ADMIN_USER,
                ResponseSpecs.entityWasCreated())
                .post(request);
    }

    // создание, которое должно вернуть 400 с ошибками по полю: проверяем весь список ошибок, порядок не важен.
    public static void createUserExpectingFieldError(CreateUserRequest request, JsonField field,
                                                     List<ErrorMessage> expectedMessages) {
        Map<String, List<String>> errors = new CrudRequester(
                RequestSpecs.adminSpec(), Endpoint.ADMIN_USER, ResponseSpecs.requestResponseBadRequest())
                .post(request)
                .extract().as(new TypeRef<Map<String, List<String>>>() {});
        assertThat(errors.get(field.getName()))
                .as("Ошибки по полю " + field.getName())
                .containsExactlyInAnyOrderElementsOf(
                        expectedMessages.stream().map(ErrorMessage::getMessage).toList());
    }

    public static List<CreateUserResponse> getUsers() {
        return getUsers(RequestSpecs.adminSpec());
    }

    // список пользователей с произвольной авторизацией (например, по токену)
    public static List<CreateUserResponse> getUsers(RequestSpecification spec) {
       return (List<CreateUserResponse>) new ValidatedCrudRequesters<CreateUserResponse>(
               RequestSpecs.adminSpec(),
               Endpoint.ADMIN_USER,ResponseSpecs.requestResponseOK())
               .getAll(CreateUserResponse[].class);
    }
    public static List<CreateUserResponse> getAllUsers() {
        return (List<CreateUserResponse>) new ValidatedCrudRequesters<CreateUserResponse>(
                RequestSpecs.adminSpec(),
                Endpoint.ADMIN_USER,
                ResponseSpecs.requestResponseOK()).getAll(CreateUserResponse[].class);
    }

    public static Optional<CreateUserResponse> findUser(long id) {
        return getUsers().stream()
                .filter(user -> user.getId() == id)
                .findFirst();
    }
}
