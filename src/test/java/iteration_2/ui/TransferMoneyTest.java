package iteration_2.ui;

import api.generators.AmountGenerator;
import api.generators.NameGenerator;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.models.TransactionData;
import api.models.TransactionType;
import api.models.UpdateProfileRequest;
import api.requests.steps.UserSteps;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ui.pages.BankAlert;
import ui.pages.TransferPage;

import java.math.BigDecimal;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

// все тесты идут с @UserSession(2): первый пользователь входит в систему, второй - получатель
public class TransferMoneyTest extends UserUiTest {
    // номер счёта, которого нет в системе
    private static final String NOT_EXISTING_ACCOUNT = "ACC99999";

    private CreateAccountResponse sender;
    private CreateAccountResponse ownReceiver;
    private CreateUserRequest otherUser;
    private CreateAccountResponse otherAccount;
    private BigDecimal senderBalance;

    // два счёта у пользователя (на счёте отправителя есть деньги) и счёт у второго пользователя
    @BeforeEach
    public void setupAccounts() {
        sender = UserSteps.createAccount(user);
        ownReceiver = UserSteps.createAccount(user);
        otherUser = SessionStorage.getUser(2);
        otherAccount = UserSteps.createAccount(otherUser);
        senderBalance = AmountGenerator.validDepositAmount();
        UserSteps.fundAccount(user, sender.getId(), senderBalance);
    }

    @UserSession(2)
    @Test
    public void userCanTransferMoneyBetweenOwnAccountsTest() {
        BigDecimal amount = randomTransferAmount();

        transferToOwnAccount(amount).checkAlertMessageAndAccept(successAlert(amount, ownReceiver));

        assertTransferSucceeded(user, ownReceiver, amount);
    }

    @UserSession(2)
    @Test
    public void userCanTransferMoneyToAnotherUserTest() {
        BigDecimal amount = randomTransferAmount();

        transfer(otherUser.getUsername(), otherAccount.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(successAlert(amount, otherAccount));

        assertTransferSucceeded(otherUser, otherAccount, amount);
    }

    @UserSession(2)
    @Test
    public void userCannotTransferWithoutConfirmationTest() {
        new TransferPage().open()
                .selectAccount(sender.getAccountNumber())
                .enterRecipientName(user.getUsername())
                .enterRecipientAccount(ownReceiver.getAccountNumber())
                .enterAmount(randomTransferAmount())
                .clickSend()
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_NOT_CONFIRMED.getMessage());

        assertNothingWasTransferred();
    }

    @UserSession(2)
    @Test
    public void userCannotSubmitEmptyFormTest() {
        new TransferPage().open().confirmDetails().clickSend()
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_NOT_CONFIRMED.getMessage());

        assertNothingWasTransferred();
    }

    public static Stream<Arguments> invalidTransferAmounts() {
        return Stream.of(
                Arguments.of(BigDecimal.ZERO, BankAlert.TRANSFER_BELOW_MINIMUM),
                Arguments.of(AmountGenerator.negativeAmount(AmountGenerator.MAX_TRANSFER), BankAlert.TRANSFER_BELOW_MINIMUM),
                Arguments.of(AmountGenerator.amountAbove(AmountGenerator.MAX_TRANSFER), BankAlert.TRANSFER_ABOVE_LIMIT));
    }

    @UserSession(2)
    @MethodSource("invalidTransferAmounts")
    @ParameterizedTest
    public void userCannotTransferInvalidAmountTest(BigDecimal amount, BankAlert expectedAlert) {
        transferToOwnAccount(amount).checkAlertMessageAndAccept(expectedAlert.getMessage());

        assertNothingWasTransferred();
    }

    @UserSession(2)
    @Test
    public void userCannotTransferMoreThanBalanceTest() {
        transferToOwnAccount(AmountGenerator.amountAbove(senderBalance))
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_INSUFFICIENT_FUNDS.getMessage());

        assertNothingWasTransferred();
    }

    // если у получателя в профиле задано имя, то введённое имя должно с ним совпадать
    @UserSession(2)
    @Test
    public void userCannotTransferWithNameNotMatchingRecipientProfileTest() {
        UserSteps.updateName(otherUser, UpdateProfileRequest.builder().name(NameGenerator.validName()).build());

        transfer(NameGenerator.validName(), otherAccount.getAccountNumber(), randomTransferAmount())
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_RECIPIENT_NAME_MISMATCH.getMessage());

        assertNothingWasTransferred(otherUser, otherAccount);
    }

    @UserSession(2)
    @Test
    public void userCannotTransferToNotExistingAccountTest() {
        transfer(user.getUsername(), NOT_EXISTING_ACCOUNT, randomTransferAmount())
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_ACCOUNT_NOT_FOUND.getMessage());

        assertNothingWasTransferred();
    }

    // если у получателя имя в профиле не задано, "Recipient Name" может быть любым
    @UserSession(2)
    @Test
    public void userCanTransferWithAnyRecipientNameTest() {
        BigDecimal amount = randomTransferAmount();

        transfer(NameGenerator.validName(), otherAccount.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(successAlert(amount, otherAccount));

        assertTransferSucceeded(otherUser, otherAccount, amount);
    }

    private BigDecimal randomTransferAmount() {
        return AmountGenerator.randomAmount(AmountGenerator.MIN_AMOUNT, senderBalance);
    }

    // UI: открыть страницу и перевести со счёта отправителя
    private TransferPage transfer(String recipientName, String recipientAccountNumber, BigDecimal amount) {
        return new TransferPage().open()
                .transfer(sender.getAccountNumber(), recipientName, recipientAccountNumber, amount);
    }

    // имя получателя фронтенд не проверяет, если оно не задано в профиле: передаём username
    private TransferPage transferToOwnAccount(BigDecimal amount) {
        return transfer(user.getUsername(), ownReceiver.getAccountNumber(), amount);
    }

    private String successAlert(BigDecimal amount, CreateAccountResponse receiver) {
        return BankAlert.TRANSFER_SUCCESSFULLY.format(amount, receiver.getAccountNumber());
    }

    // API: деньги ушли, у обоих счетов есть транзакции
    private void assertTransferSucceeded(CreateUserRequest receiverOwner, CreateAccountResponse receiver, BigDecimal amount) {
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(senderBalance.subtract(amount), within(AmountGenerator.BALANCE_DELTA));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(amount, within(AmountGenerator.BALANCE_DELTA));

        TransactionData out = UserSteps.singleTransaction(
                UserSteps.getTransactions(user, sender.getId()), TransactionType.TRANSFER_OUT);
        assertThat(out.getAmount()).isEqualByComparingTo(amount);
        assertThat(out.getRelatedAccountId()).isEqualTo(receiver.getId());

        TransactionData in = UserSteps.singleTransaction(
                UserSteps.getTransactions(receiverOwner, receiver.getId()), TransactionType.TRANSFER_IN);
        assertThat(in.getAmount()).isEqualByComparingTo(amount);
        assertThat(in.getRelatedAccountId()).isEqualTo(sender.getId());
    }

    // API: деньги остались на месте, у собственного счёта-получателя нет транзакций
    private void assertNothingWasTransferred() {
        assertNothingWasTransferred(user, ownReceiver);
    }

    // API: деньги остались на месте, у получателя нет транзакций
    private void assertNothingWasTransferred(CreateUserRequest receiverOwner, CreateAccountResponse receiver) {
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(senderBalance, within(AmountGenerator.BALANCE_DELTA));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(AmountGenerator.BALANCE_DELTA));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }
}
