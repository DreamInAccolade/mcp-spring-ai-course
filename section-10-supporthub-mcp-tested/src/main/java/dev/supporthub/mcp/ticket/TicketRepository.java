package dev.supporthub.mcp.ticket;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByAssigneeAndStatusNotOrderById(String assignee,
                                                     Status status);

    List<Ticket> findByStatusOrderById(Status status);

    @EntityGraph(attributePaths = "customer")
    List<Ticket> findByCreatedAtAfterOrderById(Instant since);

    @Query("""
            select t from Ticket t join fetch t.customer c
            where (:status is null or t.status = :status)
              and (:priority is null or t.priority = :priority)
              and (lower(t.subject) like lower(concat('%', :text, '%'))
                   or lower(c.name) like lower(concat('%', :text, '%')))
            order by case t.priority
                       when URGENT then 0 when HIGH then 1
                       when MEDIUM then 2 else 3 end,
                     t.createdAt desc
            """)
    List<Ticket> search(Status status, Priority priority, String text,
                        Limit limit);
}
