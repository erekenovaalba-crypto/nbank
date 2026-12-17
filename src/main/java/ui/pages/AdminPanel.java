package ui.pages;

import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import common.utils.RetryUtils;
import lombok.Getter;
import ui.elements.UserBadge;

import java.util.List;

import static com.codeborne.selenide.Selenide.$;
import static org.assertj.core.api.Assertions.assertThat;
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
    // контейнер списка "All Users" (локатор в одном месте)
    private SelenideElement usersContainer(){
        return $(Selectors.byText("All Users")).parent();
    }
    public List<UserBadge> getAllUsers(){
       return generatePageElement(usersContainer().findAll("li"),UserBadge::new);
    }

    // кандидаты на пользователя ищем одним запросом (XPath), а не читаем текст каждого элемента списка:
    // пользователей в системе тысячи, и по запросу на каждого тест шёл десятки секунд
    private List<UserBadge> findUserBadges(String username){
        return generatePageElement(usersContainer().$$x(".//li[contains(., '" + username + "')]"), UserBadge::new)
                .stream().filter(it -> it.getUsername().equals(username)).toList();
    }

    // список обновляется после ответа сервера, поэтому ждём появления пользователя (параметры ожидания по умолчанию)
    public UserBadge findUserByUsername(String username){
        return RetryUtils.retry(
                () -> findUserBadges(username).stream().findAny().orElse(null),
                result -> result != null
        );
    }

    // пользователя нет в списке
    public AdminPanel shouldNotHaveUser(String username){
        assertThat(findUserBadges(username)).as("Пользователь " + username + " не должен быть в списке").isEmpty();
        return this;
    }
}
