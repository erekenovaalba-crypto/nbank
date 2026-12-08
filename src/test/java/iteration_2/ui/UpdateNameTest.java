package iteration_2.ui;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.qameta.allure.selenide.AllureSelenide;
import api.models.CreateUserRequest;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.Alert;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;

import java.util.Map;

import static com.codeborne.selenide.Selectors.byAttribute;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static org.assertj.core.api.Assertions.assertThat;

public class UpdateNameTest {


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
    public void userCanUpdateNameTest() {
        // подготовка: новый пользователь без имени, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        authAs(user);

        // действие на UI: имя из двух слов
        Selenide.open("/edit-profile");
        $(byAttribute("placeholder", "Enter new name")).setValue("Ivan Petrov");
        $$("button").findBy(Condition.text("Save Changes")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("✅ Name updated successfully!");

        // проверка на UI: имя в приветствии на Dashboard
        Selenide.open("/dashboard");
        $(".welcome-text").shouldHave(Condition.text("Welcome, Ivan Petrov!"));

        // проверка на API: профиль существует и содержит новое имя
        assertThat(UserSteps.getProfile(user).getName()).isEqualTo("Ivan Petrov");
    }


    @Disabled("Дефект: имя в шапке не обновляется после смены имени")
    @Test
    public void headerShowsNewNameAfterUpdateTest() {
        // подготовка: новый пользователь без имени, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        authAs(user);

        // действие на UI: имя из двух слов, проверяем шапку
        Selenide.open("/edit-profile");
        $(byAttribute("placeholder", "Enter new name")).setValue("Ivan Petrov");
        $$("button").findBy(Condition.text("Save Changes")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("✅ Name updated successfully!");

        // проверка на UI: имя в шапке Dashboard
        Selenide.open("/dashboard");
        $(".user-name").shouldHave(Condition.text("Ivan Petrov"));
    }

    @Test
    public void userCannotUpdateNameWithOneWordTest() {
        // подготовка: новый пользователь без имени, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        authAs(user);

        // действие на UI: имя из одного слова
        Selenide.open("/edit-profile");
        $(byAttribute("placeholder", "Enter new name")).setValue("Ivan");
        $$("button").findBy(Condition.text("Save Changes")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("Name must contain two words with letters only");

        // проверка на API: профиль существует, имя не задано
        assertThat(UserSteps.getProfile(user).getName()).isNull();
    }

    @Test
    public void userCannotUpdateNameWithDigitsTest() {
        // подготовка: новый пользователь без имени, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        authAs(user);

        // действие на UI: имя с цифрой
        Selenide.open("/edit-profile");
        $(byAttribute("placeholder", "Enter new name")).setValue("Ivan Petrov1");
        $$("button").findBy(Condition.text("Save Changes")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("Name must contain two words with letters only");

        // проверка на API: профиль существует, имя не задано
        assertThat(UserSteps.getProfile(user).getName()).isNull();
    }

    @Test
    public void userCannotUpdateNameWithSymbolTest() {
        // подготовка: новый пользователь без имени, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        authAs(user);

        // действие на UI: имя со спецсимволом
        Selenide.open("/edit-profile");
        $(byAttribute("placeholder", "Enter new name")).setValue("Ivan Petrov!");
        $$("button").findBy(Condition.text("Save Changes")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("Name must contain two words with letters only");

        // проверка на API: профиль существует, имя не задано
        assertThat(UserSteps.getProfile(user).getName()).isNull();
    }

    @Test
    public void userCannotUpdateNameWithEmptyValueTest() {
        // подготовка: новый пользователь без имени, вход без формы
        CreateUserRequest user = AdminSteps.createUser();
        authAs(user);

        // действие на UI: пустое имя
        Selenide.open("/edit-profile");
        $$("button").findBy(Condition.text("Save Changes")).click();

        // проверка на UI: текст alert
        Alert alert = Selenide.switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).isEqualTo("❌ Please enter a valid name.");

        // проверка на API: профиль существует, имя не задано
        assertThat(UserSteps.getProfile(user).getName()).isNull();
    }
}
