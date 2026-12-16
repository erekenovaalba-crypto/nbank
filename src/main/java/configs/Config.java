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
        String override = System.getProperty(key);
        return override != null ? override : INSTANCE.properties.getProperty(key);
    }
}

