package ui.pages;

import lombok.Getter;
import ui.elements.AccountSelector;
import ui.elements.Button;
import ui.elements.TextInput;

import java.math.BigDecimal;

import static com.codeborne.selenide.Selenide.$;

@Getter
public class DepositPage extends MoneyOperationPage<DepositPage> {
    private final Button depositButton = Button.withText("Deposit");

    public DepositPage() {
        super(new AccountSelector($(".account-selector")), new TextInput($(".deposit-input")));
    }

    @Override
    public String url() {
        return "/deposit";
    }

    public DepositPage clickDeposit() {
        depositButton.click();
        return this;
    }

    public DepositPage deposit(String accountNumber, BigDecimal amount) {
        return selectAccount(accountNumber).enterAmount(amount).clickDeposit();
    }
}
