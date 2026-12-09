package iteration_2.ui;

import api.models.CreateUserRequest;
import common.storage.SessionStorage;
import iteration_1.ui.BaseUiTest;
import org.junit.jupiter.api.BeforeEach;

// общая база для UI-тестов под пользователем: пользователя и вход создаёт @UserSession на тесте
public abstract class UserUiTest extends BaseUiTest {
    protected CreateUserRequest user;

    @BeforeEach
    public void initUser() {
        user = SessionStorage.getUser();
    }
}
