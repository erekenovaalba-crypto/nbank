
package api.requests.skelethon;

import api.models.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import api.models.*;
@Getter
@AllArgsConstructor
public enum Endpoint {

    LOGIN("/auth/login" , LoginUserRequest.class, LoginUserResponse.class),
    ADMIN_USER("/admin/users", CreateUserRequest.class, CreateUserResponse.class),
    CREATE_ACCOUNT("/accounts", BaseModel.class, CreateAccountResponse.class ),
    // ответ депозита это счёт с обновлённым балансом и транзакциями
    DEPOSIT("/accounts/deposit", DepositRequest.class, CreateAccountResponse.class),
    TRANSFER("/accounts/transfer", TransferRequest.class, TransferResponse.class),
    ACCOUNT_TRANSACTIONS("/accounts/{accountId}/transactions", BaseModel.class, TransactionData.class),
    CUSTOMER_PROFILE("/customer/profile", UpdateProfileRequest.class, UpdateProfileResponse.class),
    CUSTOMER_ACCOUNTS("/customer/accounts", BaseModel.class, CreateAccountResponse.class);
    private  final String url;
    private  final Class<? extends BaseModel> requestModel;
    private  final Class<? extends BaseModel> responseModel;

}