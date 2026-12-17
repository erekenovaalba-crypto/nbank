package ui.elements;

import com.codeborne.selenide.SelenideElement;

// выпадающий список счетов (страницы Deposit и Transfer)
public class AccountSelector extends BaseElement {

    public AccountSelector(SelenideElement element) {
        super(element);
    }

    // пункт списка выглядит так: "ACC1 (Balance: $11.00)"; скобка нужна, чтобы ACC1 не совпал с ACC10
    public void selectAccount(String accountNumber) {
        element.selectOptionContainingText(accountNumber + " (");
    }
}
