package iteration_2.ui;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.logevents.SelenideLogger;
import models.CreateAccountResponse;
import io.qameta.allure.selenide.AllureSelenide;
import models.CreateUserRequest;
import models.TransactionData;
import models.TransactionType;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Alert;
import requests.steps.AdminSteps;
import requests.steps.UserSteps;

import java.math.BigDecimal;
import java.util.Map;

import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.$x;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

public class TransferMoneyTest {

    @BeforeAll
    public static void setupSelenoid() {
        SelenideLogger.addListener("AllureSelenide", new AllureSelenide()
                .screenshots(true)
                .savePageSource(true));
        Configuration.remote = "http://localhost:4444/wd/hub";
        Configuration.baseUrl = "http://192.168.0.13:3000";
        Configuration.browser = "chrome";
        Configuration.browserSize = "1920x1080";
        Configuration.pageLoadStrategy = "eager";   // не ждать полной загрузки всех ресурсов
        Configuration.pageLoadTimeout = 60000;
        Configuration.browserCapabilities.setCapability("selenoid:options",
                Map.of("enableVNC", true, "enableLog", true));
    }

    // вход без формы: токен получаем через API и кладём в localStorage
    private static void authAs(CreateUserRequest user) {
        String token = UserSteps.login(user);
        Selenide.open("/");
        Selenide.executeJavaScript("localStorage.setItem(arguments[0], arguments[1]);", "authToken", token);
    }

    @Test
    public void userCanTransferBetweenOwnAccountsTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        CreateAccountResponse receiver = UserSteps.createAccount(user);
        CreateUserRequest receiverOwner = user;
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        authAs(user);

        // действие на UI: перевод между своими счетами
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Name')]/following-sibling::input[1]").setValue(receiverOwner.getUsername());
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]")
                .setValue(receiver.getAccountNumber());
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("50.1");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("✅ Successfully transferred $50.1 to account " + receiver.getAccountNumber() + "!");

        // проверка на API: оба счёта существуют, балансы изменились
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("949.9"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(new BigDecimal("50.1"), within(new BigDecimal("0.005")));
        // проверка на API: у отправителя транзакция TRANSFER_OUT, у получателя TRANSFER_IN
        TransactionData out = UserSteps.singleTransaction(
                UserSteps.getTransactions(user, sender.getId()), TransactionType.TRANSFER_OUT);
        assertThat(out.getAmount()).isEqualByComparingTo(new BigDecimal("50.1"));
        assertThat(out.getRelatedAccountId()).isEqualTo(receiver.getId());
        TransactionData in = UserSteps.singleTransaction(
                UserSteps.getTransactions(receiverOwner, receiver.getId()), TransactionType.TRANSFER_IN);
        assertThat(in.getAmount()).isEqualByComparingTo(new BigDecimal("50.1"));
        assertThat(in.getRelatedAccountId()).isEqualTo(sender.getId());
    }

    @Test
    public void userCanTransferToAnotherUserTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        // получатель — другой пользователь
        CreateUserRequest receiverOwner = AdminSteps.createUser();
        CreateAccountResponse receiver = UserSteps.createAccount(receiverOwner);
        authAs(user);

        // действие на UI: перевод другому пользователю
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Name')]/following-sibling::input[1]").setValue(receiverOwner.getUsername());
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]")
                .setValue(receiver.getAccountNumber());
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("200");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("✅ Successfully transferred $200 to account " + receiver.getAccountNumber() + "!");

        // проверка на API: оба счёта существуют, балансы изменились
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("800"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(new BigDecimal("200"), within(new BigDecimal("0.005")));
        // проверка на API: у отправителя транзакция TRANSFER_OUT, у получателя TRANSFER_IN
        TransactionData out = UserSteps.singleTransaction(
                UserSteps.getTransactions(user, sender.getId()), TransactionType.TRANSFER_OUT);
        assertThat(out.getAmount()).isEqualByComparingTo(new BigDecimal("200"));
        assertThat(out.getRelatedAccountId()).isEqualTo(receiver.getId());
        TransactionData in = UserSteps.singleTransaction(
                UserSteps.getTransactions(receiverOwner, receiver.getId()), TransactionType.TRANSFER_IN);
        assertThat(in.getAmount()).isEqualByComparingTo(new BigDecimal("200"));
        assertThat(in.getRelatedAccountId()).isEqualTo(sender.getId());
    }

    @Test
    public void userCannotTransferWithoutConfirmationTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        CreateAccountResponse receiver = UserSteps.createAccount(user);
        CreateUserRequest receiverOwner = user;
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        authAs(user);

        // действие на UI: чекбокс подтверждения не отмечен
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Name')]/following-sibling::input[1]").setValue(receiverOwner.getUsername());
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]")
                .setValue(receiver.getAccountNumber());
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("50");
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Please fill all fields and confirm.");

        // проверка на API: счета существуют, деньги не ушли, переводов нет
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("1000"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }

    @Test
    public void userCannotSubmitEmptyFormTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        CreateAccountResponse receiver = UserSteps.createAccount(user);
        CreateUserRequest receiverOwner = user;
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        authAs(user);

        // действие на UI: пустая форма, чекбокс отмечен
        Selenide.open("/transfer");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Please fill all fields and confirm.");

        // проверка на API: счета существуют, деньги не ушли, переводов нет
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("1000"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }

    @Test
    public void userCannotTransferMoreThanBalanceTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        CreateAccountResponse receiver = UserSteps.createAccount(user);
        CreateUserRequest receiverOwner = user;
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("100"));
        authAs(user);

        // действие на UI: сумма больше баланса
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Name')]/following-sibling::input[1]").setValue(receiverOwner.getUsername());
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]")
                .setValue(receiver.getAccountNumber());
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("101");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Error: Invalid transfer: insufficient funds or invalid accounts");

        // проверка на API: счета существуют, деньги не ушли, переводов нет
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("100"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }

    @Test
    public void userCannotTransferAboveLimitTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        CreateAccountResponse receiver = UserSteps.createAccount(user);
        CreateUserRequest receiverOwner = user;
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        authAs(user);

        // действие на UI: сумма выше лимита
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Name')]/following-sibling::input[1]").setValue(receiverOwner.getUsername());
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]")
                .setValue(receiver.getAccountNumber());
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("10001");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Error: Transfer amount cannot exceed 10000");

        // проверка на API: счета существуют, деньги не ушли, переводов нет
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("1000"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }

    @Test
    public void userCannotTransferZeroTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        CreateAccountResponse receiver = UserSteps.createAccount(user);
        CreateUserRequest receiverOwner = user;
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        authAs(user);

        // действие на UI: нулевая сумма
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Name')]/following-sibling::input[1]").setValue(receiverOwner.getUsername());
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]")
                .setValue(receiver.getAccountNumber());
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("0");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Error: Transfer amount must be at least 0.01");

        // проверка на API: счета существуют, деньги не ушли, переводов нет
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("1000"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }

    @Test
    public void userCannotTransferNegativeAmountTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        CreateAccountResponse receiver = UserSteps.createAccount(user);
        CreateUserRequest receiverOwner = user;
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        authAs(user);

        // действие на UI: отрицательная сумма
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Name')]/following-sibling::input[1]").setValue(receiverOwner.getUsername());
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]")
                .setValue(receiver.getAccountNumber());
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("-5");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Error: Transfer amount must be at least 0.01");

        // проверка на API: счета существуют, деньги не ушли, переводов нет
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("1000"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }

    @Test
    public void userCannotTransferWithWrongRecipientNameTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        // получатель — другой пользователь
        CreateUserRequest receiverOwner = AdminSteps.createUser();
        CreateAccountResponse receiver = UserSteps.createAccount(receiverOwner);
        authAs(user);

        // действие на UI: имя не совпадает с username владельца счёта
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Name')]/following-sibling::input[1]").setValue("WrongName");
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]")
                .setValue(receiver.getAccountNumber());
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("50");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ The recipient name does not match the registered name.");

        // проверка на API: счета существуют, деньги не ушли, переводов нет
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("1000"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }

    @Test
    public void userCannotTransferToNotExistingAccountTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        CreateAccountResponse receiver = UserSteps.createAccount(user);
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        authAs(user);

        // действие на UI: номер счёта получателя не существует
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Name')]/following-sibling::input[1]").setValue(user.getUsername());
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]").setValue("ACC99999");
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("50");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ No user found with this account number.");

        // проверка на API: счета существуют, деньги не ушли, переводов нет
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("1000"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(user, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(user, receiver.getId())).isEmpty();
    }

    @Test
    public void userCannotTransferWithEmptyRecipientNameTest() {
        // подготовка: пользователь, два счёта, деньги на счёте отправителя
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse sender = UserSteps.createAccount(user);
        CreateAccountResponse receiver = UserSteps.createAccount(user);
        CreateUserRequest receiverOwner = user;
        UserSteps.fundAccount(user, sender.getId(), new BigDecimal("1000"));
        authAs(user);

        // действие на UI: имя получателя не заполнено
        Selenide.open("/transfer");
        $("select").selectOptionContainingText(sender.getAccountNumber() + " (");
        $x("//label[contains(.,'Recipient Account Number')]/following-sibling::input[1]")
                .setValue(receiver.getAccountNumber());
        $x("//label[contains(.,'Amount')]/following-sibling::input[1]").setValue("20");
        $("input[type=checkbox]").setSelected(true);
        $$("button").findBy(Condition.text("Send Transfer")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).startsWith("❌");

        // проверка на API: счета существуют, деньги не ушли, переводов нет
        assertThat(UserSteps.getBalance(user, sender.getId()))
                .isCloseTo(new BigDecimal("1000"), within(new BigDecimal("0.005")));
        assertThat(UserSteps.getBalance(receiverOwner, receiver.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(receiverOwner, receiver.getId())).isEmpty();
    }
}
