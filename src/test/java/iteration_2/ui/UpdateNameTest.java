package iteration_2.ui;

import api.generators.NameGenerator;
import api.models.CreateUserRequest;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import com.codeborne.selenide.Condition;
import iteration_1.ui.BaseUiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ui.pages.BankAlert;
import ui.pages.EditProfilePage;
import ui.pages.UserDashboard;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class UpdateNameTest extends BaseUiTest {
    private CreateUserRequest user;

    // новый пользователь, у которого имя ещё не задано; вход без формы
    @BeforeEach
    public void setupUser() {
        user = AdminSteps.createUser();
        authAsUser(user);
    }

    @Test
    public void userCanUpdateNameTest() {
        String name = NameGenerator.validName();

        // UI: смена имени, alert и новое имя в приветствии на Dashboard
        new EditProfilePage().open().changeName(name)
                .checkAlertMessageAndAccept(BankAlert.NAME_UPDATED_SUCCESSFULLY.getMessage());
        new UserDashboard().open().getWelcomeText().shouldHave(Condition.text("Welcome, " + name + "!"));

        // API: имя сохранилось в профиле
        assertThat(UserSteps.getProfile(user).getName()).isEqualTo(name);
    }

    // ДЕФЕКТ: после смены имени шапка продолжает показывать "Noname", хотя приветствие уже новое.
    // TODO: уточнить, обновляется ли шапка после перезагрузки страницы или повторного входа.
    @Disabled("Дефект: имя в шапке не обновляется после смены имени")
    @Test
    public void headerShowsNewNameAfterUpdateTest() {
        String name = NameGenerator.validName();

        new EditProfilePage().open().changeName(name)
                .checkAlertMessageAndAccept(BankAlert.NAME_UPDATED_SUCCESSFULLY.getMessage());

        new UserDashboard().open().getUserNameInHeader().shouldHave(Condition.text(name));
    }

    public static Stream<Arguments> invalidNames() {
        return Stream.of(
                Arguments.of(NameGenerator.singleWordName()),
                Arguments.of(NameGenerator.nameWithSymbol()),
                Arguments.of(NameGenerator.nameWithDigit()));
    }

    @MethodSource("invalidNames")
    @ParameterizedTest
    public void userCannotUpdateNameWithInvalidDataTest(String name) {
        new EditProfilePage().open().changeName(name)
                .checkAlertMessageAndAccept(BankAlert.NAME_INVALID.getMessage());

        // API: имя не изменилось
        assertThat(UserSteps.getProfile(user).getName()).isNull();
    }

    @Test
    public void userCannotUpdateNameWithEmptyValueTest() {
        new EditProfilePage().open().saveWithoutName()
                .checkAlertMessageAndAccept(BankAlert.NAME_EMPTY.getMessage());

        assertThat(UserSteps.getProfile(user).getName()).isNull();
    }
}
