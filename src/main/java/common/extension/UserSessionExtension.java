package common.extension;

import api.requests.steps.AdminSteps;
import common.annotations.UserSession;
import common.storage.SessionStorage;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import ui.pages.BasePage;

import static common.utils.RepeatUtils.repeat;

public class UserSessionExtension implements BeforeEachCallback {
    @Override
    public void beforeEach(ExtensionContext context) throws Exception {
        UserSession annotation = context.getRequiredTestMethod().getAnnotation(UserSession.class);
        if (annotation != null) {
            SessionStorage.clear();
            SessionStorage.addUsers(repeat(annotation.value(), AdminSteps::createUser));
            BasePage.authAsUser(SessionStorage.getUser());
        }
    }
}
