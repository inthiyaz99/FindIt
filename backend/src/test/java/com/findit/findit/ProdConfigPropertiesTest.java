package com.findit.findit;

import org.junit.jupiter.api.Test;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.MutablePropertySources;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.ResourcePropertySource;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProdConfigPropertiesTest {

    @Test
    void prodProfileResolvesRailwayMysqlTcpProxyAndRenderPort() throws Exception {
        StandardEnvironment env = new StandardEnvironment();
        MutablePropertySources sources = env.getPropertySources();
        sources.addFirst(new MapPropertySource("mock-railway-render", Map.of(
                "PORT", "10000",
                "MYSQLHOST", "switchyard.proxy.rlwy.net",
                "MYSQLPORT", "43210",
                "MYSQLDATABASE", "railway",
                "MYSQLUSER", "railuser",
                "MYSQLPASSWORD", "railpass-placeholder",
                "JWT_SECRET", "prod-secret-placeholder-at-least-32-chars",
                "CORS_ALLOWED_ORIGINS", "https://findit-web.onrender.com"
        )));
        sources.addLast(new ResourcePropertySource(new ClassPathResource("application-prod.properties")));

        assertEquals("10000", env.getProperty("server.port"));
        assertEquals(
                "jdbc:mysql://switchyard.proxy.rlwy.net:43210/railway?sslMode=VERIFY_IDENTITY&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                env.getProperty("spring.datasource.url")
        );
        assertEquals("railuser", env.getProperty("spring.datasource.username"));
        assertEquals("railpass-placeholder", env.getProperty("spring.datasource.password"));
        assertEquals("https://findit-web.onrender.com", env.getProperty("findit.cors.allowed-origins"));
    }

    @Test
    void prodProfileAllowsDbUrlUsernameAndPasswordOverrides() throws Exception {
        StandardEnvironment env = new StandardEnvironment();
        MutablePropertySources sources = env.getPropertySources();
        sources.addFirst(new MapPropertySource("mock-overrides", Map.of(
                "MYSQLHOST", "ignored-host.proxy.rlwy.net",
                "MYSQLPORT", "9999",
                "MYSQLDATABASE", "ignored_db",
                "MYSQLUSER", "ignored_user",
                "MYSQLPASSWORD", "ignored_pass",
                "DB_URL", "jdbc:mysql://custom.proxy.rlwy.net:55555/customdb?sslMode=REQUIRED&serverTimezone=UTC",
                "DB_USERNAME", "override_user",
                "DB_PASSWORD", "override_pass",
                "JWT_SECRET", "prod-secret-placeholder-at-least-32-chars"
        )));
        sources.addLast(new ResourcePropertySource(new ClassPathResource("application-prod.properties")));

        assertEquals(
                "jdbc:mysql://custom.proxy.rlwy.net:55555/customdb?sslMode=REQUIRED&serverTimezone=UTC",
                env.getProperty("spring.datasource.url")
        );
        assertEquals("override_user", env.getProperty("spring.datasource.username"));
        assertEquals("override_pass", env.getProperty("spring.datasource.password"));
    }

    @Test
    void prodProfileResolvesDbOverridesEvenWhenRailwayVarsAreAbsent() throws Exception {
        StandardEnvironment env = new StandardEnvironment();
        MutablePropertySources sources = env.getPropertySources();
        sources.addFirst(new MapPropertySource("mock-db-only", Map.of(
                "DB_URL", "jdbc:mysql://cloud-mysql.example:3306/findit?sslMode=REQUIRED&serverTimezone=UTC",
                "DB_USERNAME", "cloud_user",
                "DB_PASSWORD", "cloud_pass",
                "JWT_SECRET", "prod-secret-placeholder-at-least-32-chars"
        )));
        sources.addLast(new ResourcePropertySource(new ClassPathResource("application-prod.properties")));

        assertEquals(
                "jdbc:mysql://cloud-mysql.example:3306/findit?sslMode=REQUIRED&serverTimezone=UTC",
                env.getProperty("spring.datasource.url")
        );
        assertEquals("cloud_user", env.getProperty("spring.datasource.username"));
        assertEquals("cloud_pass", env.getProperty("spring.datasource.password"));
        assertEquals("https://find-it-seven-jade.vercel.app", env.getProperty("findit.cors.allowed-origins"));
    }
}
