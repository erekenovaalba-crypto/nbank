package iteration_1.api;

import api.models.*;
import api.models.comparison.ModelAssertions;
import api.generators.GeneratingRules;
import api.generators.RandomData;
import api.generators.RandomModelGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import api.requests.steps.AdminSteps;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

public class CreateUserTest extends BaseTest {

    @Test
    public void adminCanCreateUserWithCorrectDataTest() {
        CreateUserRequest createUserRequest = RandomModelGenerator.generate(CreateUserRequest.class);
        CreateUserResponse createUserResponse = AdminSteps.createUser(createUserRequest);
        ModelAssertions.assertThatModels(createUserRequest, createUserResponse).match();
        // GET
        Optional<CreateUserResponse> savedUser = AdminSteps.findUser(createUserResponse.getId());
        assertThat(savedUser)
                .as("Созданный пользователь должен быть в списке пользователей")
                .isPresent();
        ModelAssertions.assertThatModels(createUserRequest, savedUser.get()).match();
    }
    // некорректные логины: из одних пробелов, короче минимальной длины и с запрещённым символом
    // (значения генерируются случайно, по одному кейсу на каждый запрещённый символ)
    public static Stream<Arguments> userInvalidData() {
        Stream<Arguments> blankAndShort = Stream.of(
                // для логина из пробелов сервер возвращает две ошибки сразу, порядок не важен
                invalidUsernameCase(RandomData.getBlankUsername(),
                        ErrorMessage.USERNAME_BLANK, ErrorMessage.USERNAME_INVALID_CHARACTERS),
                invalidUsernameCase(RandomData.getTooShortUsername(), ErrorMessage.USERNAME_INVALID_LENGTH));
        Stream<Arguments> forbiddenChars = GeneratingRules.USERNAME_FORBIDDEN_CHARS.chars()
                .mapToObj(forbiddenChar -> invalidUsernameCase(
                        RandomData.getUsernameWithForbiddenChar((char) forbiddenChar),
                        ErrorMessage.USERNAME_INVALID_CHARACTERS));
        return Stream.concat(blankAndShort, forbiddenChars);
    }

    // expectedErrors: все ошибки, которые сервер должен вернуть по логину
    private static Arguments invalidUsernameCase(String username, ErrorMessage... expectedErrors) {
        return Arguments.of(username, RandomData.getPassword(), UserRole.USER.name(),
                JsonField.USERNAME, List.of(expectedErrors));
    }

    @MethodSource("userInvalidData")
    @ParameterizedTest
    public void adminCannotCreateUserWithNotCorrectDataTest(String username, String password, String role,
                                                            JsonField errorKey, List<ErrorMessage> errorValues) {
        CreateUserRequest createUserRequest = CreateUserRequest.builder()
                .username(username)
                .password(password)
                .role(role)
                .build();

        AdminSteps.createUserExpectingFieldError(createUserRequest, errorKey, errorValues);

        //  GET
        softly.assertThat(AdminSteps.getUsers())
                .extracting(CreateUserResponse::getUsername)
                .as("Пользователь с некорректными данными не должен быть создан")
                .doesNotContain(username);
    }
}
