package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import java.math.BigDecimal;

import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.$x;

@Getter
public class TransferPage extends BasePage<TransferPage> {
    // у полей формы нет id и особых классов, поэтому ищем поле по подписи (label) перед ним
    private static final String INPUT_AFTER_LABEL = "//label[contains(.,'%s')]/following-sibling::input[1]";

    private final SelenideElement accountSelector = $("select");
    private final SelenideElement recipientNameInput = $x(String.format(INPUT_AFTER_LABEL, "Recipient Name"));
    private final SelenideElement recipientAccountInput = $x(String.format(INPUT_AFTER_LABEL, "Recipient Account Number"));
    private final SelenideElement amountInput = $x(String.format(INPUT_AFTER_LABEL, "Amount"));
    private final SelenideElement confirmCheckbox = $("input[type=checkbox]");
    private final SelenideElement sendButton = $$("button").findBy(Condition.text("Send Transfer"));

    @Override
    public String url() {
        return "/transfer";
    }

    public TransferPage selectSenderAccount(String accountNumber) {
        accountSelector.selectOptionContainingText(accountNumber + " (");
        return this;
    }

    public TransferPage enterRecipientName(String name) {
        recipientNameInput.setValue(name);
        return this;
    }

    public TransferPage enterRecipientAccount(String accountNumber) {
        recipientAccountInput.setValue(accountNumber);
        return this;
    }

    public TransferPage enterAmount(BigDecimal amount) {
        amountInput.setValue(amount.toPlainString());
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
        return selectSenderAccount(senderAccountNumber)
                .enterRecipientName(recipientName)
                .enterRecipientAccount(recipientAccountNumber)
                .enterAmount(amount)
                .confirmDetails()
                .clickSend();
    }
}
