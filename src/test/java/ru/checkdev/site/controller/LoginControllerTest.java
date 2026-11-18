package ru.checkdev.site.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import ru.checkdev.site.SiteSrv;
import ru.checkdev.site.domain.Breadcrumb;
import ru.checkdev.site.dto.CredentialDTO;
import ru.checkdev.site.service.AuthService;
import ru.checkdev.site.service.ServiceUriProvider;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * CheckDev пробное собеседование
 * LoginControlTest тесты на контроллер LoginController
 *
 * @author Dmitry Stepanov
 * @version 24.09.2023 22:44
 */
@SpringBootTest(classes = SiteSrv.class)
@AutoConfigureMockMvc
class LoginControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @MockBean
    private AuthService authService;
    @MockBean
    private ServiceUriProvider uriProvider;

    private LoginController loginController;

    @BeforeEach
    void initTest() {
        loginController = new LoginController(authService);
    }

    @Test
    void whenGetLoginPageThenReturnLogin() throws Exception {
        this.mockMvc.perform(get("/login"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void whenPostSignInThenRedirectStartPage() throws Exception {
        var catDTO = new CredentialDTO();
        catDTO.setEmail("email");
        catDTO.setPassword("pass");
        var isLogin = "12345678";
        when(authService.token(
                Map.of("email", catDTO.getEmail(),
                        "password", catDTO.getPassword())))
                .thenReturn(isLogin);
        this.mockMvc.perform(post("/signIn")
                        .flashAttr("redirectUri", new String())
                        .flashAttr("topicId", new String())
                        .param("email", "email")
                        .param("password", "pass"))
                .andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account"));
    }

    @Test
    void whenRedirectFromCreateInterviewAndBack() throws Exception {
        var catDTO = new CredentialDTO();
        catDTO.setEmail("email");
        catDTO.setPassword("pass");
        var isLogin = "12345678";
        when(authService.token(
                Map.of("email", catDTO.getEmail(),
                        "password", catDTO.getPassword())))
                .thenReturn(isLogin);
        this.mockMvc.perform(post("/signIn")
                        .flashAttr("redirectUri", "/interview/createForm")
                        .flashAttr("topicId", "test")
                        .param("email", "email")
                        .param("password", "pass"))
                .andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/interview/createForm"));
    }

    @Test
    void whenPostSignInThenRedirectLoginErrorTrue() throws Exception {
        var catDTO = new CredentialDTO();
        catDTO.setEmail("email");
        catDTO.setPassword("pass");
        when(authService.token(
                Map.of("email", catDTO.getEmail(),
                        "password", catDTO.getPassword())))
                .thenReturn("");
        this.mockMvc.perform(post("/signIn")
                        .param("email", "email")
                        .param("password", "pass"))
                .andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));
    }


    @Test
    void whenLogoutRedirectStartPage() throws Exception {
        this.mockMvc.perform(get("/logout"))
                .andDo(print())
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void whenLogoutPageThenSessionInvalidate() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.getSession().setAttribute("token", 123456);
        var actualPage = loginController.logout(request);
        String token = (String) request.getSession().getAttribute("token");
        assertThat(actualPage).isEqualTo("redirect:/login");
        assertThat(token).isNull();
    }

    @Test
    void whenGetRegistrationThenReturnRegistrationPage() throws Exception {
        var breadcrumbs = List.of(new Breadcrumb("Главная", "/"), new Breadcrumb("Регистрация", "/registration"));
        this.mockMvc.perform(get("/registration"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(model().attribute("breadcrumbs", breadcrumbs))
                .andExpect(view().name("registration"));
    }
    @Test
    void registrationSubmitsToAuthAndRedirectsToLogin() throws Exception {
        mockMvc.perform(post("/registration").param("username", "Анна").param("email", "anna@example.com")
                        .param("password", "test-password").param("privacy", "true"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?registered=true"));
        org.mockito.Mockito.verify(authService).register("Анна", "anna@example.com", "test-password", true);
    }

    @Test
    void duplicateRegistrationShowsErrorWithoutEchoingPassword() throws Exception {
        org.mockito.Mockito.doThrow(new org.springframework.web.client.HttpClientErrorException(
                org.springframework.http.HttpStatus.CONFLICT)).when(authService)
                .register("Анна", "anna@example.com", "test-password", true);
        var result = mockMvc.perform(post("/registration").param("username", "Анна")
                        .param("email", "anna@example.com").param("password", "test-password").param("privacy", "true"))
                .andExpect(status().isConflict()).andExpect(view().name("registration")).andReturn();
        assertThat(result.getResponse().getContentAsString()).doesNotContain("test-password");
    }

    @Test
    void accountRequiresTokenAndDisplaysCurrentAuthUser() throws Exception {
        mockMvc.perform(get("/account")).andExpect(redirectedUrl("/login"));
        var user = new ru.checkdev.site.dto.UserInfoDTO();
        user.setId(42);
        user.setUsername("Анна");
        user.setEmail("anna@example.com");
        user.setRoles(List.of());
        when(authService.userInfo("valid-jwt")).thenReturn(user);
        mockMvc.perform(get("/account").sessionAttr("token", "valid-jwt"))
                .andExpect(status().isOk()).andExpect(view().name("account"))
                .andExpect(model().attribute("account", user));
    }

    @Test
    void expiredTokenClearsSiteSession() throws Exception {
        when(authService.userInfo("expired-jwt")).thenThrow(
                org.springframework.web.client.HttpClientErrorException.create(
                        org.springframework.http.HttpStatus.UNAUTHORIZED, "Unauthorized",
                        org.springframework.http.HttpHeaders.EMPTY, new byte[0], null));
        mockMvc.perform(get("/account").sessionAttr("token", "expired-jwt"))
                .andExpect(redirectedUrl("/login?error=true"));
    }

}