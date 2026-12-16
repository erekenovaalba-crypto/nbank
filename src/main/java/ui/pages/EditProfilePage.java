package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.Selectors;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class EditProfilePage extends BasePage<EditProfilePage> {
    private final SelenideElement nameInput = $(Selectors.byAttribute("placeholder", "Enter new name"));
    private final SelenideElement saveButton = $$("button").findBy(Condition.text("Save Changes"));

    @Override
    public String url() {
        return "/edit-profile";
    }

    public EditProfilePage changeName(String name) {
        nameInput.setValue(name);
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
