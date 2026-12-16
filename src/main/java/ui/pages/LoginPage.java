package ui.pages;

import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.WebDriverRunner;
import common.utils.RetryUtils;

import static com.codeborne.selenide.Selenide.$;

public class LoginPage extends CredentialsFormPage<LoginPage>{
    // сколько раз нажимаем кнопку, если форма не отправилась, и сколько ждём ухода со страницы после клика
    private static final int SUBMIT_ATTEMPTS = 3;
    private static final int LEAVE_PAGE_CHECK_ATTEMPTS = 6;

    private SelenideElement button =  $("button");
    @Override
    public String url() {
        return "/login";
    }

    // Если страница ещё догружается, клик может потеряться: повторяем его, пока остаёмся на странице логина.
    // Нажимаем только на странице логина, чтобы не нажать случайную кнопку уже на следующей странице.
    // Для негативных сценариев входа этот метод не подходит: форма с ошибкой будет отправлена несколько раз.
    public LoginPage login(String username, String password){
        enterCredentials(username, password);
        for (int attempt = 0; attempt < SUBMIT_ATTEMPTS && isOnLoginPage(); attempt++) {
            button.click();
            waitLeavingLoginPage();
        }
        return this;
    }

    private boolean isOnLoginPage(){
        return WebDriverRunner.url().contains(url());
    }

    private void waitLeavingLoginPage(){
        try {
            RetryUtils.retry(() -> !isOnLoginPage(), Boolean::booleanValue,
                    LEAVE_PAGE_CHECK_ATTEMPTS, RetryUtils.DEFAULT_DELAY_MILLIS);
        } catch (IllegalStateException stillOnLoginPage) {
            // не ушли со страницы: login() попробует нажать кнопку ещё раз
        }
    }
}
