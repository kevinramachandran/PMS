package org.example.service;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertiesPropertySource;
import org.springframework.core.env.StandardEnvironment;
import java.util.Map;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.*;

class SessionCookieConfigurationTest {
    @Test void cookiesFollowEffectivePortIncludingCommandLineOverrides() throws Exception {
        assertEquals("PMS_ONPREM_SESSION_165", cookieName(Map.of()));
        assertEquals("PMS_ONPREM_SESSION_8080", cookieName(Map.of("server.port", "8080")));
        assertEquals("PMS_ONPREM_SESSION_8090", cookieName(Map.of("SERVER_PORT", "8090")));
        assertEquals("PMS_ONPREM_SESSION_8080", cookieName(Map.of("server.port", "8080", "SERVER_PORT", "165")));
        assertEquals("CUSTOM_SESSION", cookieName(Map.of("server.port", "8080", "SESSION_COOKIE_NAME", "CUSTOM_SESSION")));
    }

    private String cookieName(Map<String, Object> overrides) throws Exception {
        var properties = new Properties();
        try (var input = getClass().getResourceAsStream("/application.properties")) {
            properties.load(input);
        }
        var environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().addFirst(new MapPropertySource("overrides", overrides));
        environment.getPropertySources().addLast(new PropertiesPropertySource("application", properties));
        return environment.getProperty("server.servlet.session.cookie.name");
    }
}
