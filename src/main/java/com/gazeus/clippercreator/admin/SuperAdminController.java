package com.gazeus.clippercreator.admin;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class SuperAdminController {

    private final VideoCleanupService videoCleanupService;

    public SuperAdminController(VideoCleanupService videoCleanupService) {
        this.videoCleanupService = videoCleanupService;
    }

    @GetMapping("/admin")
    public String index() {
        return "admin/index";
    }

    @PostMapping("/admin/cleanup-videos")
    public String cleanupVideos(RedirectAttributes redirectAttributes) {
        VideoCleanupResult result = videoCleanupService.cleanEligibleVideos();
        redirectAttributes.addFlashAttribute("cleanupResult", result);
        return "redirect:/admin";
    }
}
