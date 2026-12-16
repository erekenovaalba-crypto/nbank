package iteration_2.ui;

import api.generators.NameGenerator;
import api.requests.steps.UserSteps;
import com.codeborne.selenide.Condition;
import common.annotations.UserSession;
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

public class UpdateNameTest extends UserUiTest {

    @UserSession
    @Test
    public void userCanUpdateNameTest() {
        String name = NameGenerator.validName();

        // UI: смена имени, alert и новое имя в приветствии на Dashboard
        new EditProfilePage().open()
                .changeName(name)
                .checkAlertMessageAndAccept(BankAlert.NAME_UPDATED_SUCCESSFULLY.getMessage())
                .goToDashboard()
                .getWelcomeText().shouldHave(Condition.text(UserDashboard.welcomeMessage(name)));

        // API: имя сохранилось в профиле
        assertThat(UserSteps.getProfile(user).getName()).isEqualTo(name);
    }

    // ДЕФЕКТ: после смены имени шапка продолжает показывать "Noname", хотя приветствие уже новое.
    // TODO: уточнить, обновляется ли шапка после перезагрузки страницы или повторного входа.
    @Disabled("Дефект: имя в шапке не обновляется после смены имени")
    @UserSession
    @Test
    public void headerShowsNewNameAfterUpdateTest() {
        String name = NameGenerator.validName();

        new EditProfilePage().open()
                .changeName(name)
                .checkAlertMessageAndAccept(BankAlert.NAME_UPDATED_SUCCESSFULLY.getMessage())
                .goToDashboard()
                .getUserNameInHeader().shouldHave(Condition.text(name));
    }

    public static Stream<Arguments> invalidNames() {
        return Stream.of(
                Arguments.of(NameGenerator.singleWordName()),
                Arguments.of(NameGenerator.nameWithSymbol()),
                Arguments.of(NameGenerator.nameWithDigit()));
    }

    @UserSession
    @MethodSource("invalidNames")
    @ParameterizedTest
    public void userCannotUpdateNameWithInvalidDataTest(String name) {
        new EditProfilePage().open().changeName(name)
                .checkAlertMessageAndAccept(BankAlert.NAME_INVALID.getMessage());

        // API: имя не изменилось
        assertThat(UserSteps.getProfile(user).getName()).isNull();
    }

    @UserSession
    @Test
    public void userCannotUpdateNameWithEmptyValueTest() {
        new EditProfilePage().open().saveWithoutName()
                .checkAlertMessageAndAccept(BankAlert.NAME_EMPTY.getMessage());

        assertThat(UserSteps.getProfile(user).getName()).isNull();
    }
}
