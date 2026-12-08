package iteration_2.ui;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.logevents.SelenideLogger;
import com.codeborne.selenide.WebDriverConditions;
import api.models.CreateAccountResponse;
import io.qameta.allure.selenide.AllureSelenide;
import api.models.CreateUserRequest;
import api.models.TransactionData;
import api.models.TransactionType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Alert;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;

import java.math.BigDecimal;
import java.util.Map;

import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

public class DepositMoneyTest {

    // ---------- настройки браузера (пока продублированы в каждом классе) ----------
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
    public void userCanDepositMoneyTest() {
        // подготовка: пользователь и пустой счёт через API, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse account = UserSteps.createAccount(user);
        authAs(user);

        // действие на UI: депозит 100
        Selenide.open("/deposit");
        $(".account-selector").selectOptionContainingText(account.getAccountNumber() + " (");
        $(".deposit-input").setValue("100");
        $$("button").findBy(Condition.text("Deposit")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("✅ Successfully deposited $100 to account " + account.getAccountNumber() + "!");
        Selenide.webdriver().shouldHave(WebDriverConditions.urlContaining("/dashboard"));

        // проверка на API: счёт существует и баланс изменился
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(new BigDecimal("100"), within(new BigDecimal("0.005")));
        // проверка на API: появилась одна транзакция DEPOSIT на эту сумму
        TransactionData deposit = UserSteps.singleTransaction(
                UserSteps.getTransactions(user, account.getId()), TransactionType.DEPOSIT);
        assertThat(deposit.getAmount()).isEqualByComparingTo(new BigDecimal("100"));
    }

    @Test
    public void userCanDepositMaxAmountTest() {
        // подготовка: пользователь и пустой счёт через API, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse account = UserSteps.createAccount(user);
        authAs(user);

        // действие на UI: депозит на границе лимита
        Selenide.open("/deposit");
        $(".account-selector").selectOptionContainingText(account.getAccountNumber() + " (");
        $(".deposit-input").setValue("5000");
        $$("button").findBy(Condition.text("Deposit")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("✅ Successfully deposited $5000 to account " + account.getAccountNumber() + "!");
        Selenide.webdriver().shouldHave(WebDriverConditions.urlContaining("/dashboard"));

        // проверка на API: счёт существует и баланс изменился
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(new BigDecimal("5000"), within(new BigDecimal("0.005")));
        // проверка на API: появилась одна транзакция DEPOSIT на эту сумму
        TransactionData deposit = UserSteps.singleTransaction(
                UserSteps.getTransactions(user, account.getId()), TransactionType.DEPOSIT);
        assertThat(deposit.getAmount()).isEqualByComparingTo(new BigDecimal("5000"));
    }

    @Test
    public void userCanDepositMinAmountTest() {
        // подготовка: пользователь и пустой счёт через API, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse account = UserSteps.createAccount(user);
        authAs(user);

        // действие на UI: депозит минимальной суммы
        Selenide.open("/deposit");
        $(".account-selector").selectOptionContainingText(account.getAccountNumber() + " (");
        $(".deposit-input").setValue("0.01");
        $$("button").findBy(Condition.text("Deposit")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("✅ Successfully deposited $0.01 to account " + account.getAccountNumber() + "!");
        Selenide.webdriver().shouldHave(WebDriverConditions.urlContaining("/dashboard"));

        // проверка на API: счёт существует и баланс изменился
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(new BigDecimal("0.01"), within(new BigDecimal("0.005")));
        // проверка на API: появилась одна транзакция DEPOSIT на эту сумму
        TransactionData deposit = UserSteps.singleTransaction(
                UserSteps.getTransactions(user, account.getId()), TransactionType.DEPOSIT);
        assertThat(deposit.getAmount()).isEqualByComparingTo(new BigDecimal("0.01"));
    }

    @Test
    public void userCannotDepositAboveLimitTest() {
        // подготовка: пользователь и пустой счёт через API, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse account = UserSteps.createAccount(user);
        authAs(user);

        // действие на UI: сумма выше лимита
        Selenide.open("/deposit");
        $(".account-selector").selectOptionContainingText(account.getAccountNumber() + " (");
        $(".deposit-input").setValue("5001");
        $$("button").findBy(Condition.text("Deposit")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Please deposit less or equal to 5000$.");

        // проверка на API: счёт существует, баланс 0, транзакций нет
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(user, account.getId())).isEmpty();
    }

    @Test
    public void userCannotDepositZeroTest() {
        // подготовка: пользователь и пустой счёт через API, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse account = UserSteps.createAccount(user);
        authAs(user);

        // действие на UI: нулевая сумма
        Selenide.open("/deposit");
        $(".account-selector").selectOptionContainingText(account.getAccountNumber() + " (");
        $(".deposit-input").setValue("0");
        $$("button").findBy(Condition.text("Deposit")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Please enter a valid amount.");

        // проверка на API: счёт существует, баланс 0, транзакций нет
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(user, account.getId())).isEmpty();
    }

    @Test
    public void userCannotDepositNegativeAmountTest() {
        // подготовка: пользователь и пустой счёт через API, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse account = UserSteps.createAccount(user);
        authAs(user);

        // действие на UI: отрицательная сумма
        Selenide.open("/deposit");
        $(".account-selector").selectOptionContainingText(account.getAccountNumber() + " (");
        $(".deposit-input").setValue("-10");
        $$("button").findBy(Condition.text("Deposit")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Please enter a valid amount.");

        // проверка на API: счёт существует, баланс 0, транзакций нет
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(user, account.getId())).isEmpty();
    }

    @Test
    public void userCannotDepositWithoutAmountTest() {
        // подготовка: пользователь и пустой счёт через API, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse account = UserSteps.createAccount(user);
        authAs(user);

        // действие на UI: сумма не введена
        Selenide.open("/deposit");
        $(".account-selector").selectOptionContainingText(account.getAccountNumber() + " (");
        $$("button").findBy(Condition.text("Deposit")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Please enter a valid amount.");

        // проверка на API: счёт существует, баланс 0, транзакций нет
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(user, account.getId())).isEmpty();
    }

    @Test
    public void userCannotDepositWithoutSelectingAccountTest() {
        // подготовка: пользователь и пустой счёт через API, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        CreateAccountResponse account = UserSteps.createAccount(user);
        authAs(user);

        // действие на UI: счёт не выбран
        Selenide.open("/deposit");
        $(".deposit-input").setValue("100");
        $$("button").findBy(Condition.text("Deposit")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Please select an account.");

        // проверка на API: счёт существует, баланс 0, транзакций нет
        assertThat(UserSteps.getBalance(user, account.getId()))
                .isCloseTo(BigDecimal.ZERO, within(new BigDecimal("0.005")));
        assertThat(UserSteps.getTransactions(user, account.getId())).isEmpty();
    }
}
