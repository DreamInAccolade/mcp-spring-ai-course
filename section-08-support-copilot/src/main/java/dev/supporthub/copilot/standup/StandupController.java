package dev.supporthub.copilot.standup;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class StandupController {

    private final StandupAgent agent;

    StandupController(StandupAgent agent) {
        this.agent = agent;
    }

    @GetMapping(path = "/api/standup", produces = "text/plain")
    String standup() {
        return agent.standup();
    }
}
