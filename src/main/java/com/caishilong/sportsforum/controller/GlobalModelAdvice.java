package com.caishilong.sportsforum.controller;

import com.caishilong.sportsforum.repository.SectionRepository;
import com.caishilong.sportsforum.service.BusinessException;
import com.caishilong.sportsforum.service.SessionAuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
public class GlobalModelAdvice {
    private final SessionAuthService sessionAuthService;
    private final SectionRepository sectionRepository;

    public GlobalModelAdvice(SessionAuthService sessionAuthService, SectionRepository sectionRepository) {
        this.sessionAuthService = sessionAuthService;
        this.sectionRepository = sectionRepository;
    }

    @ModelAttribute("currentUser")
    public Object currentUser(HttpSession session) {
        return sessionAuthService.currentUser(session);
    }

    @ModelAttribute("sections")
    public Object sections() {
        return sectionRepository.findByEnabledTrueOrderBySortOrderAsc();
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleBusinessException(BusinessException ex, Model model) {
        model.addAttribute("error", ex.getMessage());
        return "error";
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleUploadSize(MaxUploadSizeExceededException ex, Model model) {
        model.addAttribute("error", "图片总大小超过限制：单张最大5MB，单次请求最大30MB");
        return "error";
    }
}
