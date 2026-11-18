package ru.checkdev.site.service;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "services")
public class ServiceUriProvider {
    @Getter
    @Setter
    private Map<String, String> urls = new HashMap<>();

    public String getUri(String serviceId) {
        String uri = urls.get(serviceId);
        if (uri == null || uri.isBlank()) {
            throw new IllegalArgumentException("Не настроен адрес сервиса: " + serviceId);
        }
        return uri;
    }
}
