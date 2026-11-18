package ru.checkdev.site.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.text.StringEscapeUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.client.RestClientException;
import ru.checkdev.site.dto.CategoryDTO;
import ru.checkdev.site.dto.InterviewDTO;
import ru.checkdev.site.dto.TopicLiteDTO;
import ru.checkdev.site.service.*;
import ru.checkdev.site.util.RequestResponseTools;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

import static ru.checkdev.site.util.RequestResponseTools.getToken;

@Controller
@AllArgsConstructor
@Slf4j
public class IndexController {
    private final CategoriesService categoriesService;
    private final InterviewsService interviewsService;
    private final TopicsService topicsService;

    @GetMapping({"/", "/index"})
    public String getIndexPage(Model model, HttpServletRequest request) {
        RequestResponseTools.addAttrBreadcrumbs(model, "Главная", "/");
        List<CategoryDTO> categories = List.of();
        try {
            categories = categoriesService.getMostPopular();
            categories.forEach(category -> category.setName(StringEscapeUtils.unescapeHtml4(category.getName())));
        } catch (RestClientException | JsonProcessingException exception) {
            log.warn("Не удалось загрузить категории: {}", exception.getMessage());
            model.addAttribute("categoriesUnavailable", true);
        }
        Map<Integer, TopicLiteDTO> topics = Map.of();
        try {
            topics = topicsService.liteDTTOSToMap(topicsService.getAllTopicLiteDTO());
        } catch (RestClientException exception) {
            log.warn("Не удалось загрузить темы: {}", exception.getMessage());
        }
        List<InterviewDTO> interviews = List.of();
        try {
            interviews = interviewsService.getLast();
            interviews.forEach(interview -> {
                interview.setTitle(StringEscapeUtils.unescapeHtml4(interview.getTitle()));
                interview.setAdditional(StringEscapeUtils.unescapeHtml4(interview.getAdditional()));
            });
            interviewsService.setCountWishers(interviews, getToken(request));
        } catch (RestClientException | JsonProcessingException exception) {
            log.warn("Не удалось загрузить собеседования: {}", exception.getMessage());
            model.addAttribute("interviewsUnavailable", true);
        }
        model.addAttribute("categories", categories);
        model.addAttribute("topicsLiteMap", topics);
        model.addAttribute("new_interviews", interviews);
        return "index";
    }

    @GetMapping("/indexRenew")
    public String getIndexPageWithLatestStatistic() {
        return "redirect:/";
    }
}
