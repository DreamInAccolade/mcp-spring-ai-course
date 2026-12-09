package dev.supporthub.mcp.ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NewTicket(
        @NotBlank String customer,
        @NotBlank @Size(max = 200) String subject,
        @NotBlank @Size(max = 4000) String description,
        Priority priority) {
}
