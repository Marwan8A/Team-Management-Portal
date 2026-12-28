package com.example.demo;

import jakarta.servlet.http.HttpServletResponse;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/availability/{token}")
public class AvailabilityReplyController {
    private final AvailabilityLinkService links;

    public AvailabilityReplyController(AvailabilityLinkService links) {
        this.links = links;
    }

    @ModelAttribute
    public void protectResponse(HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("X-Frame-Options", "DENY");
    }

    @GetMapping
    public String show(@PathVariable UUID token, Model model) {
        AvailabilityLinkService.Reply reply = links.details(token);
        model.addAttribute("token", token);
        model.addAttribute("fixture", reply.fixture());
        model.addAttribute("teamName", reply.fixture().team().getName());
        model.addAttribute("playerName", MatchLineup.playerName(reply.player()));
        model.addAttribute("availability", reply.availability());
        model.addAttribute("statuses", Availability.values());
        return "availability-reply";
    }

    @PostMapping
    public String respond(@PathVariable UUID token, @RequestParam Availability availability,
                          RedirectAttributes redirect) {
        links.respond(token, availability);
        redirect.addFlashAttribute("saved", true);
        return "redirect:/availability/" + token;
    }
}
