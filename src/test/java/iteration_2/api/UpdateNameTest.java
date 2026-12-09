package iteration_2.api;

import api.models.*;
import api.models.comparison.ModelAssertions;
import api.generators.NameGenerator;
import api.generators.RandomModelGenerator;
import iteration_1.ui.api.BaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import api.requests.steps.AdminSteps;
import api.requests.steps.UserSteps;
import api.spec.ResponseSpecs;

import java.util.stream.Stream;

public class UpdateNameTest extends BaseTest {

    private CreateUserRequest user;

    // у каждого теста свой новый пользователь
    @BeforeEach
    public void setupUser() {
        user = AdminSteps.createUser();
    }

    // Позитивный кейс: два слова из букв, с заглавными и строчными буквами
    public static Stream<Arguments> validNames() {
        UpdateProfileRequest capitalized = RandomModelGenerator.generate(UpdateProfileRequest.class);
        UpdateProfileRequest lowerCase = new UpdateProfileRequest(capitalized.getName().toLowerCase());
        return Stream.of(
                Arguments.of(capitalized),
                Arguments.of(lowerCase));
    }

    @MethodSource("validNames")
    @ParameterizedTest
    public void userCanUpdateNameWithValidData(UpdateProfileRequest request) {
        UpdateProfileResponse response = UserSteps.updateName(user, request);

        softly.assertThat(response.getMessage()).isEqualTo(SuccessMessage.PROFILE_UPDATED.getMessage());
        ModelAssertions.assertThatModels(request, response).match();

        //  GET
        ModelAssertions.assertThatModels(request, UserSteps.getProfile(user)).match();
    }

    // Негативный кейс: имя должно состоять из двух слов, только из букв
    public static Stream<Arguments> invalidNames() {
        return Stream.of(
                Arguments.of(new UpdateProfileRequest(NameGenerator.singleWordName())),
                Arguments.of(new UpdateProfileRequest(NameGenerator.nameWithSymbol())),
                Arguments.of(new UpdateProfileRequest(NameGenerator.nameWithDigit())),
                Arguments.of(new UpdateProfileRequest(NameGenerator.nameWithExtraSpaces())));
    }

    @MethodSource("invalidNames")
    @ParameterizedTest
    public void userCannotUpdateNameWithInvalidData(UpdateProfileRequest request) {
        String nameBefore = UserSteps.getProfile(user).getName();

        UserSteps.updateNameExpectingError(user, request,
                ResponseSpecs.requestResponseBadRequestWithMessage(ErrorMessage.INVALID_NAME));
        //GET
        softly.assertThat(UserSteps.getProfile(user).getName())
                .as("Имя в профиле не должно измениться")
                .isEqualTo(nameBefore);
    }
}
