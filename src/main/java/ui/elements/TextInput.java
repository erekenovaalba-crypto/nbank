package ui.elements;

import com.codeborne.selenide.SelenideElement;

// текстовое поле формы
public class TextInput extends BaseElement {

    public TextInput(SelenideElement element) {
        super(element);
    }

    public void enter(String value) {
        element.setValue(value);
    }
}
