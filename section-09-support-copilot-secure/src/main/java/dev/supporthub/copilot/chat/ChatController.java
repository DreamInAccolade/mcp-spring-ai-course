package dev.supporthub.copilot.chat;

import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/chat")
class ChatController {

    record Question(String message) {
    }

    private final CopilotService copilot;

    ChatController(CopilotService copilot) {
        this.copilot = copilot;
    }

    @PostMapping("/{conversationId}")
    CopilotReply ask(@PathVariable String conversationId,
            @RequestBody Question question) {
        return copilot.ask(conversationId, question.message());
    }

    @PostMapping("/{conversationId}/decisions")
    CopilotReply decide(@PathVariable String conversationId,
            @RequestBody Map<String, Boolean> decisions) {
        return copilot.decide(conversationId, decisions);
    }

    @GetMapping(path = "/{conversationId}/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    Flux<ServerSentEvent<Object>> stream(@PathVariable String conversationId,
            @RequestParam String message) {
        return copilot.stream(conversationId, message);
    }
}
