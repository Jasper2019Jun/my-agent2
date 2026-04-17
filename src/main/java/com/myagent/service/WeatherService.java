package com.myagent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.myagent.config.ConfigLoader;
import com.myagent.model.WeatherData;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

public class WeatherService {
    private static final Logger logger = LoggerFactory.getLogger(WeatherService.class);
    private final OkHttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String apiUrl;

    public WeatherService() {
        this.httpClient = new OkHttpClient();
        this.objectMapper = new ObjectMapper();
        this.apiKey = ConfigLoader.getOpenWeatherMapApiKey();
        this.apiUrl = ConfigLoader.getOpenWeatherMapApiUrl();
    }

    public WeatherData getWeatherByCity(String city) {
        return getWeatherByCityAndCountry(city, null);
    }

    public WeatherData getWeatherByCityAndCountry(String city, String country) {
        String location = country != null && !country.isEmpty() 
                ? city + "," + country 
                : city;
        
        String url = String.format("%s?q=%s&appid=%s&units=metric&lang=zh_cn",
                apiUrl, location, apiKey);

        logger.info("获取天气数据: {}", city);
        
        Request request = new Request.Builder()
                .url(url)
                .get()
                .build();

        System.out.println(url);

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("获取天气数据失败: " + response.code() + " - " + response.message());
            }

            String responseBody = response.body().string();
            return parseWeatherResponse(responseBody);
        } catch (IOException e) {
            logger.error("获取天气数据时发生错误", e);
            throw new RuntimeException("获取天气数据失败: " + e.getMessage(), e);
        }
    }

    private WeatherData parseWeatherResponse(String responseBody) throws IOException {
        JsonNode root = objectMapper.readTree(responseBody);
        
        WeatherData weatherData = new WeatherData();
        weatherData.setCity(root.path("name").asText());
        
        JsonNode sys = root.path("sys");
        weatherData.setCountry(sys.path("country").asText());
        
        JsonNode main = root.path("main");
        weatherData.setTemperature(main.path("temp").asDouble());
        weatherData.setFeelsLike(main.path("feels_like").asDouble());
        weatherData.setHumidity(main.path("humidity").asDouble());
        weatherData.setPressure(main.path("pressure").asInt());
        
        JsonNode weather = root.path("weather").get(0);
        weatherData.setWeatherMain(weather.path("main").asText());
        weatherData.setWeatherDescription(weather.path("description").asText());
        
        JsonNode wind = root.path("wind");
        weatherData.setWindSpeed(wind.path("speed").asDouble());
        
        weatherData.setVisibility(root.path("visibility").asInt());
        
        logger.info("天气数据解析完成: {} - {}°C", 
                weatherData.getCity(), weatherData.getTemperature());
        
        return weatherData;
    }
}
