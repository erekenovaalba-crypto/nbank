package ui.pages;

import com.codeborne.selenide.Selectors;
import lombok.Getter;
import ui.elements.Button;
import ui.elements.TextInput;

import static com.codeborne.selenide.Selenide.$;

@Getter
public class EditProfilePage extends BasePage<EditProfilePage> {
    private final TextInput nameInput = new TextInput($(Selectors.byAttribute("placeholder", "Enter new name")));
    private final Button saveButton = Button.withText("Save Changes");

    @Override
    public String url() {
        return "/edit-profile";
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

    // переход на Dashboard, цепочка не прерывается
    public UserDashboard goToDashboard() {
        return getPage(UserDashboard.class).open();
    }
}
