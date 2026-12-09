package ui.pages;

import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Selenide.$;
@Getter
public class UserDashboard extends BasePage<UserDashboard>{
    // имя по умолчанию, пока пользователь не задал своё
    public static final String DEFAULT_USER_NAME = "noname";

    private final SelenideElement welcomeText = $(Selectors.byClassName("welcome-text"));
    private final SelenideElement createNewAccount = $(Selectors.byText("➕ Create New Account"));
    // имя пользователя в шапке (рядом с логином)
    private final SelenideElement userNameInHeader = $(Selectors.byClassName("user-name"));

    @Override
    public String url() {
        return "/dashboard";
    }
    public UserDashboard createNewAccount(){
        createNewAccount.click();
        return this;
    }

    // текст приветствия на Dashboard
    public static String welcomeMessage(String name){
        return "Welcome, " + name + "!";
    }
}
