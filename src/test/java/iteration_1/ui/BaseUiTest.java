package iteration_1.ui;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.logevents.SelenideLogger;
import common.extension.AdminSessionExtension;
import common.extension.BrowserMatchExtension;
import common.extension.UserSessionExtension;
import io.qameta.allure.selenide.AllureSelenide;
import iteration_1.api.BaseTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

@ExtendWith(BrowserMatchExtension.class)
@ExtendWith(AdminSessionExtension.class)
@ExtendWith(UserSessionExtension.class)
public class BaseUiTest extends BaseTest {
    // явные таймауты UI: ожидание элемента и загрузка страницы (внешние ресурсы в контейнере браузера грузятся долго)
    private static final long ELEMENT_TIMEOUT_MS = 10_000;
    private static final long PAGE_LOAD_TIMEOUT_MS = 60_000;
    private static boolean configured;

    // настройки Selenide общие для всех потоков, поэтому задаём их один раз
    @BeforeAll
    public static synchronized void setupSelenoid() {
        if (configured) {
            return;
        }
        Configuration.remote = configs.Config.getProperty("uiRemote");
        Configuration.baseUrl = configs.Config.getProperty("uiBaseUrl");
        Configuration.browser = configs.Config.getProperty("browser");
        Configuration.browserSize = configs.Config.getProperty("browserSize");
        Configuration.pageLoadStrategy = "eager";
        Configuration.pageLoadTimeout = PAGE_LOAD_TIMEOUT_MS;
        Configuration.timeout = ELEMENT_TIMEOUT_MS;
        Configuration.browserCapabilities.setCapability("selenoid:options",
                Map.of("enableVNC", true, "enableLog", true)
        );
        configured = true;
    }

    // слушатель Selenide хранится отдельно для каждого потока, поэтому добавляем его перед каждым тестом
    @BeforeEach
    public void addAllureListener() {
        SelenideLogger.addListener("AllureSelenide", new AllureSelenide()
                .screenshots(true)
                .savePageSource(true));
    }
}
