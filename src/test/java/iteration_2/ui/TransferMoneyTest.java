package iteration_2.ui;

import api.generators.AmountGenerator;
import api.generators.NameGenerator;
import api.models.CreateAccountResponse;
import api.models.CreateUserRequest;
import api.models.TransactionData;
import api.models.TransactionType;
import api.models.UpdateProfileRequest;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import iteration_1.ui.BaseUiTest;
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

public class TransferMoneyTest extends BaseUiTest {
    // номер счёта, которого нет в системе
    private static final String NOT_EXISTING_ACCOUNT = "ACC99999";

    private CreateUserRequest user;
    private CreateAccountResponse sender;
    private CreateAccountResponse ownReceiver;
    private BigDecimal senderBalance;

    // у каждого теста свой пользователь с двумя счетами; на счёте отправителя есть деньги
    @BeforeEach
    public void setupUser() {
        user = AdminSteps.createUser();
        sender = UserSteps.createAccount(user);
        ownReceiver = UserSteps.createAccount(user);
        senderBalance = AmountGenerator.validDepositAmount();
        UserSteps.fundAccount(user, sender.getId(), senderBalance);
        authAsUser(user);
    }

    @Test
    public void userCanTransferMoneyBetweenOwnAccountsTest() {
        BigDecimal amount = AmountGenerator.randomAmount(AmountGenerator.MIN_AMOUNT, senderBalance);

        // имя получателя фронтенд не проверяет, передаём username получателя
        new TransferPage().open()
                .transfer(sender.getAccountNumber(), user.getUsername(), ownReceiver.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_SUCCESSFULLY.format(amount, ownReceiver.getAccountNumber()));

        assertTransferSucceeded(user, ownReceiver, amount);
    }

    @Test
    public void userCanTransferMoneyToAnotherUserTest() {
        CreateUserRequest otherUser = AdminSteps.createUser();
        CreateAccountResponse otherAccount = UserSteps.createAccount(otherUser);
        BigDecimal amount = AmountGenerator.randomAmount(AmountGenerator.MIN_AMOUNT, senderBalance);

        new TransferPage().open()
                .transfer(sender.getAccountNumber(), otherUser.getUsername(), otherAccount.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_SUCCESSFULLY.format(amount, otherAccount.getAccountNumber()));

        assertTransferSucceeded(otherUser, otherAccount, amount);
    }

    @Test
    public void userCannotTransferWithoutConfirmationTest() {
        BigDecimal amount = AmountGenerator.randomAmount(AmountGenerator.MIN_AMOUNT, senderBalance);

        new TransferPage().open()
                .selectSenderAccount(sender.getAccountNumber())
                .enterRecipientName(user.getUsername())
                .enterRecipientAccount(ownReceiver.getAccountNumber())
                .enterAmount(amount)
                .clickSend()
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_NOT_CONFIRMED.getMessage());

        assertNothingWasTransferred(user, ownReceiver);
    }

    @Test
    public void userCannotSubmitEmptyFormTest() {
        new TransferPage().open().confirmDetails().clickSend()
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_NOT_CONFIRMED.getMessage());

        assertNothingWasTransferred(user, ownReceiver);
    }

    public static Stream<Arguments> invalidTransferAmounts() {
        return Stream.of(
                Arguments.of(BigDecimal.ZERO, BankAlert.TRANSFER_BELOW_MINIMUM),
                Arguments.of(AmountGenerator.negativeAmount(AmountGenerator.MAX_TRANSFER), BankAlert.TRANSFER_BELOW_MINIMUM),
                Arguments.of(AmountGenerator.amountAbove(AmountGenerator.MAX_TRANSFER), BankAlert.TRANSFER_ABOVE_LIMIT));
    }

    @MethodSource("invalidTransferAmounts")
    @ParameterizedTest
    public void userCannotTransferInvalidAmountTest(BigDecimal amount, BankAlert expectedAlert) {
        new TransferPage().open()
                .transfer(sender.getAccountNumber(), user.getUsername(), ownReceiver.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(expectedAlert.getMessage());

        assertNothingWasTransferred(user, ownReceiver);
    }

    @Test
    public void userCannotTransferMoreThanBalanceTest() {
        BigDecimal amount = AmountGenerator.amountAbove(senderBalance);

        new TransferPage().open()
                .transfer(sender.getAccountNumber(), user.getUsername(), ownReceiver.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_INSUFFICIENT_FUNDS.getMessage());

        assertNothingWasTransferred(user, ownReceiver);
    }

    // если у получателя в профиле задано имя, то введённое имя должно с ним совпадать
    @Test
    public void userCannotTransferWithNameNotMatchingRecipientProfileTest() {
        CreateUserRequest otherUser = AdminSteps.createUser();
        CreateAccountResponse otherAccount = UserSteps.createAccount(otherUser);
        UserSteps.updateName(otherUser, UpdateProfileRequest.builder().name(NameGenerator.validName()).build());
        BigDecimal amount = AmountGenerator.randomAmount(AmountGenerator.MIN_AMOUNT, senderBalance);

        new TransferPage().open()
                .transfer(sender.getAccountNumber(), NameGenerator.validName(), otherAccount.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_RECIPIENT_NAME_MISMATCH.getMessage());

        assertNothingWasTransferred(otherUser, otherAccount);
    }

    @Test
    public void userCannotTransferToNotExistingAccountTest() {
        BigDecimal amount = AmountGenerator.randomAmount(AmountGenerator.MIN_AMOUNT, senderBalance);

        new TransferPage().open()
                .transfer(sender.getAccountNumber(), user.getUsername(), NOT_EXISTING_ACCOUNT, amount)
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_ACCOUNT_NOT_FOUND.getMessage());

        assertNothingWasTransferred(user, ownReceiver);
    }

    // поле "Recipient Name" фронтенд не проверяет: перевод идёт по номеру счёта получателя
    @Test
    public void userCanTransferWithAnyRecipientNameTest() {
        CreateUserRequest otherUser = AdminSteps.createUser();
        CreateAccountResponse otherAccount = UserSteps.createAccount(otherUser);
        BigDecimal amount = AmountGenerator.randomAmount(AmountGenerator.MIN_AMOUNT, senderBalance);

        new TransferPage().open()
                .transfer(sender.getAccountNumber(), NameGenerator.validName(), otherAccount.getAccountNumber(), amount)
                .checkAlertMessageAndAccept(BankAlert.TRANSFER_SUCCESSFULLY.format(amount, otherAccount.getAccountNumber()));

        assertTransferSucceeded(otherUser, otherAccount, amount);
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

    // API: деньги остались на месте, у получателя нет транзакций
    private void assertNothingWasTransferred(CreateUserRequest receiverOwner, CreateAccountResponse receiver) {
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(senderBalance, within(AmountGenerator.BALANCE_DELTA));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(AmountGenerator.BALANCE_DELTA));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }
}
