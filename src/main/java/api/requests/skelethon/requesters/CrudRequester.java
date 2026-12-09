package api.requests.skelethon.requesters;

import api.models.CreateUserResponse;
import api.requests.skelethon.interfaces.GetAllEndpointInterface;
import api.spec.RequestSpecs;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import api.models.BaseModel;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.HttpRequest;
import api.requests.skelethon.interfaces.CrudEndpointInterface;
import org.apache.http.HttpStatus;

import static io.restassured.RestAssured.given;

public class CrudRequester extends HttpRequest implements CrudEndpointInterface, GetAllEndpointInterface {
    public CrudRequester(RequestSpecification requestSpecification, Endpoint endpoint, ResponseSpecification responseSpecification) {
        super(requestSpecification, endpoint, responseSpecification);
    }

    // POST без тела, например создание счёта
    @Override
    public ValidatableResponse post() {
        return validate(request().post(endpoint.getUrl()));
    }

    @Override
    public ValidatableResponse post(BaseModel model) {
        return validate(request().body(model).post(endpoint.getUrl()));
    }

    @Override
    public ValidatableResponse get() {
        return validate(request().get(endpoint.getUrl()));
    }

    @Override
    public ValidatableResponse get(long id) {
        return validate(request().get(endpoint.getUrl(), id));
    }

    @Override
    public ValidatableResponse update(BaseModel model) {
        return validate(request().body(model).put(endpoint.getUrl()));
    }

    @Override
    public ValidatableResponse update(long id, BaseModel model) {
        return validate(request().body(model).put(endpoint.getUrl(), id));
    }

    @Override
    public ValidatableResponse delete(long id) {
        return validate(request().delete(endpoint.getUrl(), id));
    }

    // каждый запрос начинается с одной и той же спецификации
    private RequestSpecification request() {
        return given().spec(requestSpecification);
    }

    private ValidatableResponse validate(Response response) {
        return response.then().assertThat().spec(responseSpecification);
    }

    @Override
    public ValidatableResponse getAll(Class<?> clazz) {
        return  given()
                .spec(requestSpecification)
                .get(endpoint.getUrl())
                .then().assertThat()
                .spec(responseSpecification);
    }
}
