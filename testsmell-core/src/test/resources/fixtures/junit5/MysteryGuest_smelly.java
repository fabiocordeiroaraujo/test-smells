package fixtures.junit5;

import okhttp3.OkHttpClient;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.reactive.function.client.WebClient;

import javax.sql.DataSource;
import java.io.File;
import java.net.URL;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class MysteryGuest_smelly {

    @Test
    void withFile() {
        File file = new File("data.txt");
        assertNotNull(file);
    }

    @Test
    void withUrl() throws Exception {
        URL url = new URL("https://example.com");
        assertNotNull(url);
    }

    @Test
    void withJdbc() throws Exception {
        DriverManager.getConnection("jdbc:h2:mem:test");
    }

    @Test
    void withHttpClient() {
        HttpClient.newHttpClient();
    }

    @Test
    void withModernHttpClients() {
        OkHttpClient okHttpClient = new OkHttpClient();
        RestTemplate restTemplate = new RestTemplate();
        WebClient webClient = WebClient.create("https://example.com");
        assertNotNull(okHttpClient);
        assertNotNull(restTemplate);
        assertNotNull(webClient);
    }

    @Test
    void withEnvironment() {
        System.getenv("HOME");
        System.getProperty("user.home");
    }

    @Test
    void withNioRead() throws Exception {
        Path path = Path.of("README.md");
        Files.readString(path);
    }

    @Test
    void withDataSource(DataSource dataSource) throws Exception {
        dataSource.getConnection();
    }
}
