package ui.pages;

import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Selenide.$;

// общая часть страниц с полями логина и пароля (Login и Admin)
public abstract class CredentialsFormPage<T extends CredentialsFormPage<T>> extends BasePage<T> {
    private final SelenideElement usernameInput = $(Selectors.byAttribute("placeholder", "Username"));
    private final SelenideElement passwordInput = $(Selectors.byAttribute("placeholder", "Password"));

    @SuppressWarnings("unchecked")
    protected T enterCredentials(String username, String password) {
        usernameInput.sendKeys(username);
        passwordInput.sendKeys(password);
        return (T) this;
    }
}
