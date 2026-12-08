package ui.pages;

import api.models.ErrorMessage;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
public enum BankAlert {
    USER_CREATED_SUCCESSFULLY("✅ User created successfully!"),
    USERNAME_MUST_BE_BETWEEN_3_AND_15_CHARACTERS("Username must be between 3 and 15 characters"),
    ACCOUNT_CREATED_SUCCESSFULLY("✅ New Account Created! Account Number: "),

    // ✅ Successfully deposited $100 to account ACC1!
    DEPOSIT_SUCCESSFULLY("✅ Successfully deposited $%s to account %s!"),
    DEPOSIT_INVALID_AMOUNT("❌ Please enter a valid amount."),
    DEPOSIT_ACCOUNT_NOT_SELECTED("❌ Please select an account."),
    // ❌ Please deposit less or equal to 5000$.
    DEPOSIT_ABOVE_LIMIT("❌ Please deposit less or equal to %s$."),

    // ✅ Successfully transferred $50 to account ACC2!
    TRANSFER_SUCCESSFULLY("✅ Successfully transferred $%s to account %s!"),
    TRANSFER_NOT_CONFIRMED("❌ Please fill all fields and confirm."),
    TRANSFER_RECIPIENT_NAME_MISMATCH("❌ The recipient name does not match the registered name."),
    TRANSFER_ACCOUNT_NOT_FOUND("❌ No user found with this account number."),
    // ошибки сервера фронтенд показывает с префиксом "❌ Error: "
    TRANSFER_INSUFFICIENT_FUNDS("❌ Error: " + ErrorMessage.INVALID_TRANSFER.getMessage()),
    TRANSFER_ABOVE_LIMIT("❌ Error: " + ErrorMessage.TRANSFER_AMOUNT_EXCEEDS_LIMIT.getMessage()),
    TRANSFER_BELOW_MINIMUM("❌ Error: " + ErrorMessage.TRANSFER_AMOUNT_TOO_SMALL.getMessage()),

    NAME_UPDATED_SUCCESSFULLY("✅ Name updated successfully!"),
    NAME_EMPTY("❌ Please enter a valid name."),
    // у этого сообщения фронтенд не показывает значок
    NAME_INVALID(ErrorMessage.INVALID_NAME.getMessage());

    private final String message;

    BankAlert(String message) {
        this.message = message;
    }

    // подставляет значения в шаблон; фронтенд показывает сумму ровно так, как её ввели (2798.30, а не 2798.3)
    public String format(Object... args) {
        Object[] values = new Object[args.length];
        for (int i = 0; i < args.length; i++) {
            values[i] = args[i] instanceof BigDecimal amount ? amount.toPlainString() : args[i];
        }
        return String.format(message, values);
    }
}
