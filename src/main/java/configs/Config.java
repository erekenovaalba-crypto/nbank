package configs;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class Config {
    public static final String SERVER = "apiBaseUrl";
    public static final String API_VERSION = "apiVersion";
    private static final String CONFIG_FILE = "config.properties";
    private static final Config INSTANCE = new Config();
    private final Properties properties = new Properties();
    private Config(){
        try(InputStream input = getClass().getClassLoader().getResourceAsStream(CONFIG_FILE)){
            if (input == null){
                throw new RuntimeException(CONFIG_FILE + " not found in resources");
            }
            properties.load(input);
        } catch (IOException e){
            throw  new RuntimeException("Fail to load " + CONFIG_FILE, e);
        }
    }

    // значение из -Dключ=... (например, -DapiBaseUrl=...) важнее config.properties: так контейнеру можно сменить адреса без пересборки
    public static String getProperty(String key){
        // ПРИОРИТЕТ 1 - это системное свойство baseApiUrl =..
        String systemValue = System.getProperty(key);

        if (systemValue != null) {
            return systemValue;
        }

        // ПРИОРИТЕТ 2 - это переменная окружения baseApiUrl - BASEAPIURL
        // admin.username -> ADMIN_USERNAME
        String envKey = key.toUpperCase().replace('.', '_');

        String envValue = System.getenv(envKey);
        if (envValue != null) {
            return envValue;
        }

        // ПРИОРИТЕТ 3 - это config.properties
        return INSTANCE.properties.getProperty(key);
    }
}

