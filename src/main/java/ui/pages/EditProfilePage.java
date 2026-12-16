package ui.pages;

import api.requests.skelethon.Endpoint;
import com.codeborne.selenide.Selectors;
import common.utils.RetryUtils;
import lombok.Getter;
import ui.elements.Button;
import ui.elements.TextInput;

import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.executeJavaScript;

@Getter
public class EditProfilePage extends BasePage<EditProfilePage> {
    private final TextInput nameInput = new TextInput($(Selectors.byAttribute("placeholder", "Enter new name")));
    private final Button saveButton = Button.withText("Save Changes");

    // завершился ли запрос с указанным адресом (браузер добавляет запись о ресурсе, когда ответ получен)
    private static final String REQUEST_FINISHED_JS =
            "return performance.getEntriesByType('resource').some(entry => entry.name.includes(arguments[0]));";

    @Override
    public String url() {
        return "/edit-profile";
    }

    // Страница сама запрашивает профиль и может после этого сбросить поле, в которое уже ввели имя
    // (тогда сохранялось пустое имя). Поэтому после открытия ждём, пока запрос профиля завершится.
    // Если запроса нет, ждём ограниченное время и продолжаем.
    @Override
    public EditProfilePage open() {
        EditProfilePage page = super.open();
        page.waitForProfileRequest();
        return page;
    }

    private void waitForProfileRequest() {
        try {
            RetryUtils.retry(
                    () -> Boolean.TRUE.equals(executeJavaScript(REQUEST_FINISHED_JS, Endpoint.CUSTOMER_PROFILE.getUrl())),
                    Boolean::booleanValue);
        } catch (IllegalStateException requestNotSeen) {
            // запроса профиля на этой странице не было: продолжаем без него
        }
    }

    public EditProfilePage changeName(String name) {
        nameInput.enter(name);
        saveButton.click();
        return this;
    }

    // пустое имя: поле не трогаем
    public EditProfilePage saveWithoutName() {
        saveButton.click();
        return this;
    }
    public UserDashboard goToDashboard() {
        return getPage(UserDashboard.class).open();
    }
}
