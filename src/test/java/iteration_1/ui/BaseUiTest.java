package iteration_1.ui;

import api.models.CreateUserRequest;
import api.spec.RequestSpecs;
import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.qameta.allure.selenide.AllureSelenide;
import iteration_1.ui.api.BaseTest;
import org.junit.jupiter.api.BeforeAll;

import java.util.Map;

import static com.codeborne.selenide.Selenide.executeJavaScript;

public class BaseUiTest extends BaseTest {
    @BeforeAll
    public static void setupSelenoid() {
        SelenideLogger.addListener("AllureSelenide", new AllureSelenide()
                .screenshots(true)
                .savePageSource(true));
        Configuration.remote = configs.Config.getProperty("uiRemote");
        Configuration.baseUrl = configs.Config.getProperty("uiBaseUrl");
        Configuration.browser = configs.Config.getProperty("browser");
        Configuration.browserSize = configs.Config.getProperty("browserSize");
        Configuration.pageLoadStrategy = "eager";
        Configuration.pageLoadTimeout = 60000;
        Configuration.browserCapabilities.setCapability("selenoid:options",
                Map.of("enableVNC", true, "enableLog", true)
        );
    }
    public void authAsUser(String username, String password){
        Selenide.open("/");
        String userAuthHeader = RequestSpecs.getUserAuthHeader(username,password);
        executeJavaScript("localStorage.setItem('authToken', arguments[0]);", userAuthHeader);
    }
    public void authAsUser(CreateUserRequest createUserRequest){
        authAsUser(createUserRequest.getUsername(),createUserRequest.getPassword());
    }
}
