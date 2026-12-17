package common.storage;

import api.models.CreateUserRequest;
import api.requests.steps.UserSteps;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

// Пользователи текущего теста. Тесты идут параллельно, поэтому у каждого потока своё хранилище (ThreadLocal):
// тест видит только тех пользователей, которых создало расширение @UserSession для него самого.
public class SessionStorage {
    private static final ThreadLocal<LinkedHashMap<CreateUserRequest, UserSteps>> USERS =
            ThreadLocal.withInitial(LinkedHashMap::new);

    private SessionStorage(){}

    public static void addUsers(List<CreateUserRequest> users){
        for(CreateUserRequest user: users){
            USERS.get().put(user, new UserSteps(user.getUsername(), user.getPassword()));
        }
    }
    public static CreateUserRequest getUser(int number){
        return new ArrayList<>(USERS.get().keySet()).get(number - 1);
    }
    public static CreateUserRequest getUser(){
        return getUser(1);
    }
    public static UserSteps getSteps(int number){
        return new ArrayList<>(USERS.get().values()).get(number - 1);
    }
    public static UserSteps getSteps(){
        return getSteps(1);
    }
    // remove(), а не clear(): поток из пула переиспользуется, ничего не должно оставаться от прошлого теста
    public static void clear(){
        USERS.remove();
    }
}
