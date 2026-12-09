package api.requests.skelethon.requesters;

import api.requests.skelethon.interfaces.GetAllEndpointInterface;
import io.restassured.response.ValidatableResponse;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
import api.models.BaseModel;
import api.requests.skelethon.Endpoint;
import api.requests.skelethon.HttpRequest;
import api.requests.skelethon.interfaces.CrudEndpointInterface;

import java.util.Arrays;

public class ValidatedCrudRequesters<M extends BaseModel> extends HttpRequest implements CrudEndpointInterface, GetAllEndpointInterface {
    private final CrudRequester crudRequester;

    public ValidatedCrudRequesters(RequestSpecification requestSpecification, Endpoint endpoint, ResponseSpecification responseSpecification) {
        super(requestSpecification, endpoint, responseSpecification);
        this.crudRequester = new CrudRequester(requestSpecification, endpoint, responseSpecification);
    }

    @Override
    public M post() {
        return toModel(crudRequester.post());
    }

    @Override
    public M post(BaseModel model) {
        return toModel(crudRequester.post(model));
    }

    @Override
    public M get() {
        return toModel(crudRequester.get());
    }

    @Override
    public M get(long id) {
        return toModel(crudRequester.get(id));
    }

    @Override
    public M update(BaseModel model) {
        return toModel(crudRequester.update(model));
    }

    @Override
    public M update(long id, BaseModel model) {
        return toModel(crudRequester.update(id, model));
    }

    @Override
    public Object delete(long id) {
        return crudRequester.delete(id);
    }

    @SuppressWarnings("unchecked")
    private M toModel(ValidatableResponse response) {
        return (M) response.extract().as(endpoint.getResponseModel());
    }

    @Override
    public Object getAll(Class<?> clazz) {
        M[] array  = (M[]) crudRequester.getAll(clazz).extract().as(clazz);
        return Arrays.asList(array);
    }
}
