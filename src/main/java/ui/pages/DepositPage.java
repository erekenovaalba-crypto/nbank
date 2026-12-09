package ui.pages;

import com.codeborne.selenide.Condition;
import com.codeborne.selenide.SelenideElement;
import lombok.Getter;

import java.math.BigDecimal;

import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;

@Getter
public class DepositPage extends BasePage<DepositPage> {
    private final SelenideElement accountSelector = $(".account-selector");
    private final SelenideElement amountInput = $(".deposit-input");
    private final SelenideElement depositButton = $$("button").findBy(Condition.text("Deposit"));

    @Override
    public String url() {
        return "/deposit";
    }

    // пункт списка выглядит так: "ACC1 (Balance: $11.00)"; скобка нужна, чтобы ACC1 не совпал с ACC10
    public DepositPage selectAccount(String accountNumber) {
        accountSelector.selectOptionContainingText(accountNumber + " (");
        return this;
    }

    public DepositPage enterAmount(BigDecimal amount) {
        amountInput.setValue(amount.toPlainString());
        return this;
    }

    public DepositPage clickDeposit() {
        depositButton.click();
        return this;
    }

    public DepositPage deposit(String accountNumber, BigDecimal amount) {
        return selectAccount(accountNumber).enterAmount(amount).clickDeposit();
    }
}
