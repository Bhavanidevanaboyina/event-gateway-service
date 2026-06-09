package com.eventledger.gateway.service;

import com.eventledger.gateway.client.AccountServiceClient;
import com.eventledger.gateway.dto.AccountTransactionRequest;
import com.eventledger.gateway.dto.EventRequest;
import com.eventledger.gateway.dto.EventResponse;
import com.eventledger.gateway.entity.Event;
import com.eventledger.gateway.exception.DuplicateEventException;
import com.eventledger.gateway.repository.EventRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventService {

    private final EventRepository eventRepository;

    private final AccountServiceClient accountServiceClient;

    // NOTE: CircuitBreaker removed from createEvent. It will be applied only to the helper.
    public ResponseEntity<EventResponse> createEvent(
            EventRequest request,
            String traceId
    ) {

        log.info(
                "Processing eventId={} accountId={}",
                request.getEventId(),
                request.getAccountId()
        );

        Optional<Event> existingEvent =
                eventRepository.findByEventId(
                        request.getEventId()
                );

        // Idempotency check
        if (existingEvent.isPresent()) {

            log.info(
                    "Duplicate event detected: {}",
                    request.getEventId()
            );

            // keep throwing — GlobalExceptionHandler maps this to 409 Conflict
            throw new DuplicateEventException(
                    "Duplicate event: "
                            + request.getEventId()
            );
        }

        // Save locally first
        Event event = Event.builder()
                .eventId(
                        request.getEventId()
                )
                .accountId(
                        request.getAccountId()
                )
                .type(
                        request.getType()
                )
                .amount(
                        request.getAmount()
                )
                .currency(
                        request.getCurrency()
                )
                .eventTimestamp(
                        request.getEventTimestamp()
                )
                .metadata(
                        request.getMetadata() != null
                                ? request.getMetadata().toString()
                                : null
                )
                .build();

        Event savedEvent =
                eventRepository.save(event);

        log.info(
                "Event saved locally: {}",
                savedEvent.getEventId()
        );

        // Prepare Account Service request
        AccountTransactionRequest
                accountRequest =
                AccountTransactionRequest
                        .builder()
                        .eventId(
                                request.getEventId()
                        )
                        .type(
                                request.getType()
                        )
                        .amount(
                                request.getAmount()
                        )
                        .eventTimestamp(
                                request.getEventTimestamp()
                        )
                        .build();

        log.info(
                "Calling Account Service for eventId={}",
                request.getEventId()
        );

        // Call the circuit-breaker-wrapped helper (CB only applies to this helper)
        applyTransactionWithCircuitBreaker(request.getAccountId(), accountRequest, traceId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        mapToResponse(
                                savedEvent
                        )
                );
    }

    // GET /events/{eventId}
    public EventResponse getEventById(
            String eventId
    ) {

        Event event =
                eventRepository
                        .findByEventId(
                                eventId
                        )
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Event not found"
                                )
                        );

        return mapToResponse(event);
    }

    // GET /events?accountId=
    public List<EventResponse> getEventsByAccountId(
            String accountId
    ) {

        return eventRepository
                .findByAccountIdOrderByEventTimestampAsc(
                        accountId
                )
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // CircuitBreak the remote call only. Fallback logs and does not throw.
    @CircuitBreaker(name = "accountService", fallbackMethod = "applyTransactionFallback")
    private void applyTransactionWithCircuitBreaker(
            String accountId,
            AccountTransactionRequest accountRequest,
            String traceId
    ) {
        accountServiceClient.applyTransaction(accountId, accountRequest, traceId);
    }

    // Fallback for the helper: same params + Exception
    // Do NOT throw here — event already persisted; just log the issue.
    public void applyTransactionFallback(
            String accountId,
            AccountTransactionRequest accountRequest,
            String traceId,
            Exception ex
    ) {
        log.error("Account Service unavailable for eventId={} accountId={}",
                accountRequest.getEventId(), accountId, ex);
        // Intentionally do not rethrow: allow createEvent to return 201 (event persisted).
        // Consider flagging the event or adding a retry mechanism here.
    }

    // Mapping method
    private EventResponse mapToResponse(
            Event event
    ) {

        return EventResponse.builder()
                .eventId(
                        event.getEventId()
                )
                .accountId(
                        event.getAccountId()
                )
                .type(
                        event.getType().name()
                )
                .amount(
                        event.getAmount()
                )
                .currency(
                        event.getCurrency()
                )
                .eventTimestamp(
                        event.getEventTimestamp()
                )
                .build();
    }
}