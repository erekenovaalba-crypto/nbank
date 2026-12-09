package ui.pages;

import com.codeborne.selenide.SelenideElement;
import lombok.Getter;
import ui.elements.AccountSelector;
import ui.elements.Button;
import ui.elements.TextInput;

import java.math.BigDecimal;

import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$x;

@Getter
public class TransferPage extends MoneyOperationPage<TransferPage> {
    // у полей формы нет id и особых классов, поэтому ищем поле по подписи (label) перед ним
    private static final String INPUT_AFTER_LABEL = "//label[contains(.,'%s')]/following-sibling::input[1]";

    private final TextInput recipientNameInput = inputAfterLabel("Recipient Name");
    private final TextInput recipientAccountInput = inputAfterLabel("Recipient Account Number");
    private final SelenideElement confirmCheckbox = $("input[type=checkbox]");
    private final Button sendButton = Button.withText("Send Transfer");

    public TransferPage() {
        super(new AccountSelector($("select")), inputAfterLabel("Amount"));
    }

    private static TextInput inputAfterLabel(String label) {
        return new TextInput($x(String.format(INPUT_AFTER_LABEL, label)));
    }

    @Override
    public String url() {
        return "/transfer";
    }

    public TransferPage enterRecipientName(String name) {
        recipientNameInput.enter(name);
        return this;
    }

    public TransferPage enterRecipientAccount(String accountNumber) {
        recipientAccountInput.enter(accountNumber);
        return this;
    }

    public TransferPage confirmDetails() {
        confirmCheckbox.setSelected(true);
        return this;
    }

    public TransferPage clickSend() {
        sendButton.click();
        return this;
    }

    // полностью заполненная форма с подтверждением
    public TransferPage transfer(String senderAccountNumber, String recipientName,
                                 String recipientAccountNumber, BigDecimal amount) {
        return selectAccount(senderAccountNumber)
                .enterRecipientName(recipientName)
                .enterRecipientAccount(recipientAccountNumber)
                .enterAmount(amount)
                .confirmDetails()
                .clickSend();
    }
}
