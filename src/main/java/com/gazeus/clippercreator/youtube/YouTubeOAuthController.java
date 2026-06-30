package com.gazeus.clippercreator.youtube;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
public class YouTubeOAuthController {

    private static final String STATE_SESSION_KEY = "youtubeOAuthState";

    private final YouTubeOAuthService youTubeOAuthService;

    public YouTubeOAuthController(YouTubeOAuthService youTubeOAuthService) {
        this.youTubeOAuthService = youTubeOAuthService;
    }

    @GetMapping("/settings/youtube/connect")
    public String connect(Authentication authentication,
                          HttpServletRequest request,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        try {
            String state = UUID.randomUUID().toString();
            session.setAttribute(STATE_SESSION_KEY, state);
            return "redirect:" + youTubeOAuthService.authorizationUrl(authentication.getName(), redirectUri(request), state);
        } catch (YouTubePublishingException e) {
            redirectAttributes.addFlashAttribute("youtubeOAuthError",
                    e.getMessage());
            return "redirect:/settings";
        }
    }

    @GetMapping("/settings/youtube/callback")
    public String callback(@RequestParam String code,
                           @RequestParam String state,
                           Authentication authentication,
                           HttpServletRequest request,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        Object expectedState = session.getAttribute(STATE_SESSION_KEY);
        session.removeAttribute(STATE_SESSION_KEY);
        if (!state.equals(expectedState)) {
            redirectAttributes.addFlashAttribute("youtubeOAuthError", "Autorizacao do YouTube invalida. Tente novamente.");
            return "redirect:/settings";
        }
        youTubeOAuthService.handleCallback(authentication.getName(), code, redirectUri(request));
        redirectAttributes.addFlashAttribute("youtubeConnected", true);
        return "redirect:/settings";
    }

    private String redirectUri(HttpServletRequest request) {
        return request.getRequestURL().toString().replace(request.getRequestURI(), "/settings/youtube/callback");
    }
}
