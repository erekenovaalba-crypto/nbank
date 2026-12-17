package ui.elements;

import com.codeborne.selenide.SelenideElement;
import common.utils.RetryUtils;

// текстовое поле формы
public class TextInput extends BaseElement {

    public TextInput(SelenideElement element) {
        super(element);
    }

    // страница может ещё догружаться и сбросить поле, поэтому вводим заново, пока значение не закрепится
    public void enter(String value) {
        RetryUtils.retry(
                () -> {
                    element.setValue(value);
                    return element.getValue();
                },
                value::equals);
    }
}
