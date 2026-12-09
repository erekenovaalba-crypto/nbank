package ui.elements;

import com.codeborne.selenide.SelenideElement;

public class UserBadge extends BaseElement{

    public UserBadge(SelenideElement element) {
        super(element);
    }

    // текст читаем при обращении, а не в конструкторе: элемент не «замерзает» на момент создания
    public String getUsername() {
        return element.getText().split("\n")[0];
    }
}
