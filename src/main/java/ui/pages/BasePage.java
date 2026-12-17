package ui.pages;
import api.models.CreateUserRequest;
import api.spec.RequestSpecs;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.Selenide;
import com.codeborne.selenide.SelenideElement;
import org.openqa.selenium.Alert;
import ui.elements.BaseElement;

import java.util.List;
import java.util.function.Function;

import static com.codeborne.selenide.Selenide.*;
import static org.assertj.core.api.Assertions.assertThat;

public abstract class BasePage<T extends BasePage> {
    public abstract String url();
    public T open(){
       return Selenide.open(url(),(Class<T>) this.getClass());
    }
    public <T extends BasePage> T getPage(Class<T> pageClass){
        return  Selenide.page(pageClass);
    }
    public T checkAlertMessageAndAccept(String bankAlert){
        Alert alert = switchTo().alert();
        String text = alert.getText();
        alert.accept();
        assertThat(text).contains(bankAlert);
        return (T) this;
    }
    public static void authAsUser(String username, String password){
        Selenide.open("/");
        String userAuthHeader = RequestSpecs.getUserAuthHeader(username,password);
        executeJavaScript("localStorage.setItem('authToken', arguments[0]);", userAuthHeader);
    }
    public static void authAsUser(CreateUserRequest createUserRequest){
        authAsUser(createUserRequest.getUsername(),createUserRequest.getPassword());
    }
    protected <T extends BaseElement> List<T> generatePageElement(ElementsCollection elementsCollection, Function<SelenideElement, T> constructor){
        return elementsCollection.stream().map(constructor).toList();
    }
}
