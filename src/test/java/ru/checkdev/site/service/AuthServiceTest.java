package ru.checkdev.site.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class AuthServiceTest {
    private MockRestServiceServer server;
    private AuthService service;

    @BeforeEach
    void setup() {
        var client = new RestTemplate();
        server = MockRestServiceServer.bindTo(client).build();
        var addresses = new ServiceUriProvider();
        addresses.setUrls(Map.of("auth", "http://auth:9900"));
        service = new AuthService(addresses, client);
    }

    @Test
    void sendsJsonCredentialsAndReadsJwt() throws Exception {
        server.expect(requestTo("http://auth:9900/login")).andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"email\":\"anna@example.com\",\"password\":\"password-123\"}"))
                .andRespond(withSuccess("{\"access_token\":\"signed-jwt\",\"token_type\":\"Bearer\",\"expires_in\":900}",
                        MediaType.APPLICATION_JSON));
        assertThat(service.token(Map.of("email", "anna@example.com", "password", "password-123"))).isEqualTo("signed-jwt");
        server.verify();
    }

    @Test
    void registersUsingAuthJsonContract() {
        server.expect(requestTo("http://auth:9900/registration")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"username\":\"Anna\",\"email\":\"anna@example.com\",\"password\":\"password-123\",\"privacy\":true}"))
                .andRespond(withStatus(HttpStatus.CREATED));
        service.register("Anna", "anna@example.com", "password-123", true);
        server.verify();
    }

    @Test
    void readsCurrentUserAndAdaptsRoleStrings() throws Exception {
        server.expect(requestTo("http://auth:9900/user")).andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer signed-jwt"))
                .andRespond(withSuccess("{\"id\":42,\"username\":\"Anna\",\"email\":\"anna@example.com\",\"roles\":[\"ROLE_ADMIN\"]}",
                        MediaType.APPLICATION_JSON));
        var user = service.userInfo("signed-jwt");
        assertThat(user.getId()).isEqualTo(42);
        assertThat(user.getRoles().get(0).getValue()).isEqualTo("ROLE_ADMIN");
        assertThat(user.getPassword()).isNull();
        server.verify();
    }
}
