package ui.elements;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.SelenideElement;

import static com.codeborne.selenide.Selenide.$$;

// кнопка, которую ищем по тексту
public class Button extends BaseElement {

    public Button(SelenideElement element) {
        super(element);
    }

    public static Button withText(String text) {
        return new Button($$("button").findBy(Condition.text(text)));
    }

    public void click() {
        element.click();
    }
}
