package com.gazeus.clippercreator.settings;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import com.gazeus.clippercreator.youtube.YouTubeOAuthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SettingsController {

    private final SettingsService settingsService;
    private final YouTubeOAuthService youTubeOAuthService;

    public SettingsController(SettingsService settingsService, YouTubeOAuthService youTubeOAuthService) {
        this.settingsService = settingsService;
        this.youTubeOAuthService = youTubeOAuthService;
    }

    @GetMapping("/settings")
    public String edit(Authentication authentication, Model model) {
        prepare(authentication, model, settingsService.settingsForm(authentication.getName()));
        return "settings/edit";
    }

    @PostMapping("/settings")
    public String update(@Valid @ModelAttribute("settingsForm") SettingsForm form,
                         BindingResult bindingResult,
                         Authentication authentication,
                         Model model,
                         RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            prepare(authentication, model, form);
            return "settings/edit";
        }
        settingsService.updateSettings(authentication.getName(), form);
        redirectAttributes.addFlashAttribute("settingsUpdated", true);
        return "redirect:/settings";
    }

    private void prepare(Authentication authentication, Model model, SettingsForm form) {
        model.addAttribute("email", authentication.getName());
        model.addAttribute("settingsForm", form);
        model.addAttribute("downloadQualities", DownloadQuality.values());
        model.addAttribute("youtubeOAuthConfigured", youTubeOAuthService.isConfigured()
                || settingsService.youtubeOAuthConfigured(authentication.getName()));
        model.addAttribute("youtubeConnected", settingsService.youtubeConnected(authentication.getName()));
    }
}
