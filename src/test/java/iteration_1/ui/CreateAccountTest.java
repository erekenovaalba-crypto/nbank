package iteration_1.ui;

import api.requests.steps.UserSteps;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import org.junit.jupiter.api.Test;
import api.requests.steps.AdminSteps;
import ui.pages.BankAlert;
import ui.pages.UserDashboard;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateAccountTest extends BaseUiTest{
    @Test
    public void userCanCreateAccountTest() {
        CreateUserRequest user = AdminSteps.createUser();
        authAsUser(user);
       new UserDashboard().open().createNewAccount();
    List<CreateAccountResponse> createAccounts =  new UserSteps(user.getUsername(),user.getPassword())
             .getAllAccounts();
    assertThat(createAccounts).hasSize(1);
        new UserDashboard().checkAlertMessageAndAccept
                (BankAlert.ACCOUNT_CREATED_SUCCESSFULLY.getMessage() + createAccounts.getFirst().getAccountNumber());
        assertThat(createAccounts.getFirst().getBalance()).isZero();
    }
}