package iteration_1.ui.api;

import api.models.AuthConstants;
import api.models.CreateUserRequest;
import io.restassured.specification.RequestSpecification;
import api.models.comparison.ModelAssertions;
import org.junit.jupiter.api.Test;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;

public class LoginUserTest extends BaseTest {

    //войти админом
    @Test
    public void adminCanGenerateAuthTokenTest() {
        String token = UserSteps.login(AuthConstants.ADMIN_USERNAME, AuthConstants.ADMIN_PASSWORD);
        softly.assertThat(token).as("Токен админа").isNotBlank();
        // токен должен реально давать доступ: админский запрос с ним проходит (статус 200 проверяет спецификация)
        AdminSteps.getUsers(UserSteps.specWithToken(token));
    }

    @Test
    public void userCanGenerateAuthTokenTest() {
        CreateUserRequest userRequest = AdminSteps.createUser();
        String token = UserSteps.login(userRequest);
        softly.assertThat(token).as("Токен пользователя").isNotBlank();

        // GET профиля
        RequestSpecification tokenSpec = UserSteps.specWithToken(token);
        // профиль, полученный по токену, должен принадлежать залогиненному пользователю
        ModelAssertions.assertThatModels(userRequest, UserSteps.getProfile(tokenSpec)).match();
    }
}
