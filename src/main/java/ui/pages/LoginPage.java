package ui.pages;

import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Selenide.$;

public class LoginPage extends CredentialsFormPage<LoginPage>{

    private SelenideElement button =  $("button");
    @Override
    public String url() {
        return "/login";
    }
    public LoginPage login(String username, String password){
        enterCredentials(username, password);
        button.click();
        return this;
    }
}
