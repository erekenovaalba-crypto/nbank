package iteration_1.ui;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.logevents.SelenideLogger;
import common.extension.AdminSessionExtension;
import common.extension.BrowserMatchExtension;
import common.extension.UserSessionExtension;
import io.qameta.allure.selenide.AllureSelenide;
import iteration_1.ui.api.BaseTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

@ExtendWith(BrowserMatchExtension.class)
@ExtendWith(AdminSessionExtension.class)
@ExtendWith(UserSessionExtension.class)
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
}
