package ru.checkdev.site.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import ru.checkdev.site.dto.CredentialDTO;
import ru.checkdev.site.service.AuthService;
import ru.checkdev.site.util.RequestResponseTools;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class LoginController {
    private final AuthService authService;

    @GetMapping("/login")
    public String loginPage(@ModelAttribute("redirectUri") String redirectUri,
                            @ModelAttribute("topicId") String topicId,
                            @RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "unavailable", required = false) String unavailable,
                            @RequestParam(value = "interviewId", required = false) String interviewId,
                            Model model) {
        RequestResponseTools.addAttrBreadcrumbs(model, "Главная", "/", "Авторизация", "/login");
        if (error != null) {
            model.addAttribute("errorMessage", "Email или пароль введены неверно!");
        }
        if (unavailable != null) {
            model.addAttribute("errorMessage", "Сервис авторизации недоступен. Попробуйте позже.");
        }
        model.addAttribute("redirectUri", redirectUri);
        model.addAttribute("topicId", topicId);
        model.addAttribute("interviewId", interviewId);
        return "login";
    }

    @PostMapping("/signIn")
    public String signIn(@ModelAttribute CredentialDTO credentialDTO,
                         @ModelAttribute("redirectUri") String redirectUri,
                         @ModelAttribute("topicId") String topicId,
                         @ModelAttribute("interviewId") String interviewId,
                         RedirectAttributes redirectAttributes,
                         HttpServletRequest request) throws JsonProcessingException {
        String token;
        try {
            token = authService.token(Map.of("email", credentialDTO.getEmail(),
                    "password", credentialDTO.getPassword()));
        } catch (RestClientException exception) {
            return "redirect:/login?unavailable=true";
        }
        if (token.isEmpty()) {
            return "redirect:/login?error=true";
        }
        request.getSession();
        request.changeSessionId();
        request.getSession().setAttribute("token", token);
        if (redirectUri != null && redirectUri.startsWith("/") && !redirectUri.startsWith("//")
                && !redirectUri.contains("\\") && !redirectUri.contains("\r") && !redirectUri.contains("\n")) {
            if (!topicId.isEmpty()) {
                redirectAttributes.addFlashAttribute("topicId", topicId);
            } else if (!interviewId.isEmpty()) {
                redirectAttributes.addFlashAttribute("interviewId", interviewId);
            }
            return "redirect:" + redirectUri;
        }
        return "redirect:/account";
    }

    @GetMapping("/registration")
    public String registration(Model model) {
        RequestResponseTools.addAttrBreadcrumbs(model, "Главная", "/", "Регистрация", "/registration");
        return "registration";
    }

    @PostMapping("/registration")
    public String register(@RequestParam String username, @RequestParam String email,
                           @RequestParam String password, @RequestParam(defaultValue = "false") boolean privacy,
                           Model model, HttpServletResponse response) {
        try {
            authService.register(username, email, password, privacy);
            return "redirect:/login?registered=true";
        } catch (HttpClientErrorException exception) {
            if (exception.getRawStatusCode() != 400 && exception.getRawStatusCode() != 409) {
                throw exception;
            }
            response.setStatus(exception.getRawStatusCode());
            model.addAttribute("errorMessage", exception.getRawStatusCode() == 409
                    ? "Этот email уже зарегистрирован. Войдите в аккаунт."
                    : "Проверьте имя, email, пароль (8–72 символа, до 72 байт UTF-8) и согласие на обработку данных.");
        } catch (RestClientException exception) {
            response.setStatus(503);
            model.addAttribute("errorMessage", "Сервис регистрации недоступен. Попробуйте позже.");
        }
        model.addAttribute("username", username);
        model.addAttribute("email", email);
        return registration(model);
    }

    @GetMapping("/account")
    public String account(HttpServletRequest request, HttpServletResponse response, Model model)
            throws JsonProcessingException {
        var session = request.getSession(false);
        var token = session == null ? null : (String) session.getAttribute("token");
        if (token == null) {
            return "redirect:/login";
        }
        try {
            model.addAttribute("account", authService.userInfo(token));
            RequestResponseTools.addAttrBreadcrumbs(model, "Аккаунт", "/account");
            return "account";
        } catch (HttpClientErrorException.Unauthorized exception) {
            session.invalidate();
            return "redirect:/login?error=true";
        } catch (RestClientException exception) {
            response.setStatus(503);
            model.addAttribute("errorMessage", "Сервис авторизации недоступен. Попробуйте позже.");
            return "login";
        }
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login";
    }
}
