package ui.pages;

import lombok.Getter;
import ui.elements.AccountSelector;
import ui.elements.TextInput;

import java.math.BigDecimal;

// общая часть страниц Deposit и Transfer: выбор счёта и ввод суммы
@Getter
public abstract class MoneyOperationPage<T extends MoneyOperationPage<T>> extends BasePage<T> {
    private final AccountSelector accountSelector;
    private final TextInput amountInput;

    protected MoneyOperationPage(AccountSelector accountSelector, TextInput amountInput) {
        this.accountSelector = accountSelector;
        this.amountInput = amountInput;
    }

    @SuppressWarnings("unchecked")
    public T selectAccount(String accountNumber) {
        accountSelector.selectAccount(accountNumber);
        return (T) this;
    }

    @SuppressWarnings("unchecked")
    public T enterAmount(BigDecimal amount) {
        amountInput.enter(amount.toPlainString());
        return (T) this;
    }
}
