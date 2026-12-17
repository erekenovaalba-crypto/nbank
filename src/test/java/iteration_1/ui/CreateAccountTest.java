package iteration_1.ui;

import api.models.CreateAccountResponse;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import org.junit.jupiter.api.Test;
import ui.pages.BankAlert;
import ui.pages.UserDashboard;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateAccountTest extends BaseUiTest{
    @Test
    @UserSession
    public void userCanCreateAccountTest() {

        // alert приходит после ответа сервера: сначала ждём его, и только потом проверяем API
        new UserDashboard().open().createNewAccount()
                .checkAlertMessageAndAccept(BankAlert.ACCOUNT_CREATED_SUCCESSFULLY.getMessage());

        List<CreateAccountResponse> createAccounts = SessionStorage.getSteps().getAllAccounts();
        assertThat(createAccounts).hasSize(1);
        assertThat(createAccounts.getFirst().getBalance()).isZero();

    }
}