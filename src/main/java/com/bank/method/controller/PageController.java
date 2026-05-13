package com.bank.method.controller;

import com.bank.method.dto.AnalysisResultDTO;
import com.bank.method.model.DataUpload;
import com.bank.method.service.RiskAnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

/**
 * Контроллер для отображения веб-страниц
 */
@Controller
@RequestMapping("/")
@RequiredArgsConstructor
@Slf4j
public class PageController {

    private final RiskAnalysisService riskAnalysisService;

    /**
     * Главная страница - загрузка файла
     */
    @GetMapping
    public String index() {
        log.info("Запрос главной страницы");
        return "index";
    }

    /**
     * Страница результатов анализа
     */
    @GetMapping("/results/{uploadId}")
    public String results(@PathVariable Long uploadId, Model model) {
        log.info("Запрос страницы результатов для uploadId: {}", uploadId);

        try {
            AnalysisResultDTO results = riskAnalysisService.getAnalysisResults(uploadId);
            model.addAttribute("results", results);
            model.addAttribute("uploadId", uploadId);
            
            return "results";

        } catch (Exception e) {
            log.error("Ошибка загрузки результатов", e);
            model.addAttribute("error", "Не удалось загрузить результаты: " + e.getMessage());
            return "error";
        }
    }

    /**
     * Страница истории загрузок
     */
    @GetMapping("/history")
    public String history(Model model) {
        log.info("Запрос страницы истории");

        try {
            List<DataUpload> uploads = riskAnalysisService.getAllUploads();
            model.addAttribute("uploads", uploads);
            
            return "history";

        } catch (Exception e) {
            log.error("Ошибка загрузки истории", e);
            model.addAttribute("error", "Не удалось загрузить историю: " + e.getMessage());
            return "error";
        }
    }
}
