package iteration_2.ui;

import api.generators.AmountGenerator;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.models.TransactionData;
import api.models.TransactionType;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import com.codeborne.selenide.Condition;
import iteration_1.ui.BaseUiTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ui.pages.BankAlert;
import ui.pages.DepositPage;
import ui.pages.UserDashboard;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

public class DepositMoneyTest extends BaseUiTest {
    private CreateUserRequest user;
    private CreateAccountResponse account;

    // у каждого теста свой пользователь и свой пустой счёт; вход без формы
    @BeforeEach
    public void setupUser() {
        user = AdminSteps.createUser();
        account = UserSteps.createAccount(user);
        authAsUser(user);
    }

    public static Stream<Arguments> validDepositAmounts() {
        return Stream.of(
                Arguments.of(AmountGenerator.MIN_AMOUNT),
                Arguments.of(AmountGenerator.MAX_DEPOSIT),
                Arguments.of(AmountGenerator.validDepositAmount()));
    }

    @MethodSource("validDepositAmounts")
    @ParameterizedTest
    public void userCanDepositMoneyTest(BigDecimal amount) {
        // UI: депозит, alert и переход на Dashboard
        new DepositPage().open().deposit(account.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(BankAlert.DEPOSIT_SUCCESSFULLY.format(amount, account.getAccountNumber()))
                .getPage(UserDashboard.class).getWelcomeText().shouldBe(Condition.visible);

        // API: баланс счёта и транзакция
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(amount, within(AmountGenerator.BALANCE_DELTA));
        TransactionData deposit = UserSteps.singleTransaction(
                UserSteps.getTransactions(user, account.getId()), TransactionType.DEPOSIT);
        assertThat(deposit.getAmount()).isEqualByComparingTo(amount);
    }

    public static Stream<Arguments> invalidDepositAmounts() {
        return Stream.of(
                Arguments.of(BigDecimal.ZERO, BankAlert.DEPOSIT_INVALID_AMOUNT),
                Arguments.of(AmountGenerator.negativeAmount(AmountGenerator.MAX_DEPOSIT), BankAlert.DEPOSIT_INVALID_AMOUNT),
                Arguments.of(AmountGenerator.amountAbove(AmountGenerator.MAX_DEPOSIT), BankAlert.DEPOSIT_ABOVE_LIMIT));
    }

    @MethodSource("invalidDepositAmounts")
    @ParameterizedTest
    public void userCannotDepositInvalidAmountTest(BigDecimal amount, BankAlert expectedAlert) {
        new DepositPage().open().deposit(account.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(expectedAlert.format(AmountGenerator.MAX_DEPOSIT));

        assertAccountIsEmpty();
    }

    @Test
    public void userCannotDepositWithoutAmountTest() {
        new DepositPage().open().selectAccount(account.getAccountNumber()).clickDeposit()
                .checkAlertMessageAndAccept(BankAlert.DEPOSIT_INVALID_AMOUNT.getMessage());

        assertAccountIsEmpty();
    }

    @Test
    public void userCannotDepositWithoutSelectingAccountTest() {
        new DepositPage().open().enterAmount(AmountGenerator.validDepositAmount()).clickDeposit()
                .checkAlertMessageAndAccept(BankAlert.DEPOSIT_ACCOUNT_NOT_SELECTED.getMessage());

        assertAccountIsEmpty();
    }

    // API: счёт существует, баланс 0, транзакций нет
    private void assertAccountIsEmpty() {
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(BigDecimal.ZERO, within(AmountGenerator.BALANCE_DELTA));
        assertThat(UserSteps.getTransactions(user, account.getId())).isEmpty();
    }
}
