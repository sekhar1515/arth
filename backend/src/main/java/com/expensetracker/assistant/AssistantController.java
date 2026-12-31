package com.expensetracker.assistant;

import com.expensetracker.auth.CurrentUser;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {
    private final AssistantService service;
    private final AiAssistantService ai;

    public AssistantController(AssistantService service, AiAssistantService ai) {
        this.service = service;
        this.ai = ai;
    }

    public record AskRequest(String question) {
    }

    @PostMapping("/ask")
    public AssistantService.Answer ask(@RequestBody AskRequest req) {
        return service.ask(CurrentUser.id(), req.question());
    }

    public record AiRequest(String question, boolean shareConfirmed) {}

    @GetMapping("/ai-status")
    public java.util.Map<String, Boolean> aiStatus() {
        return java.util.Map.of("configured", ai.configured());
    }

    @PostMapping("/ai-explain")
    public AiAssistantService.Result aiExplain(@RequestBody AiRequest req) {
        return ai.explain(CurrentUser.id(), req.question(), req.shareConfirmed());
    }

    @GetMapping("/examples")
    public List<String> examples() {
        return service.examples();
    }
}
