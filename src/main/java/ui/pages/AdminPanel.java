package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;
import ui.elements.UserBadge;

import java.util.List;

import static com.codeborne.selenide.Selenide.$;
@Getter
public class AdminPanel extends CredentialsFormPage<AdminPanel>{
    private final SelenideElement adminPanelText = $(Selectors.byText("Admin Panel"));
    private final SelenideElement addUserButton = $(Selectors.byText("Add User"));
    @Override
    public String url() {
        return "/admin";
    }
    public  AdminPanel createUser(String username, String password){
        enterCredentials(username, password);
        addUserButton.click();
        return this;
    }
    public List<UserBadge> getAllUsers(){
       ElementsCollection elementsCollection =  $(Selectors.byText("All Users")).parent().findAll("li");
       return generatePageElement(elementsCollection,UserBadge::new);
    }

    // ждёт, пока пользователь появится в списке, и только потом возвращает список
    public List<UserBadge> getAllUsers(String expectedUsername){
        $(Selectors.byText("All Users")).parent().findAll("li")
                .findBy(Condition.text(expectedUsername)).shouldBe(Condition.visible);
        return getAllUsers();
    }

}
