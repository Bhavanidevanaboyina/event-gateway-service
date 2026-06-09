package com.eventledger.gateway.controller;

import com.eventledger.gateway.dto.EventRequest;
import com.eventledger.gateway.dto.EventResponse;
import com.eventledger.gateway.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService
            eventService;

    @PostMapping
    public ResponseEntity<EventResponse>
    createEvent(

            @Valid
            @RequestBody
            EventRequest request,

            @RequestHeader(
                    value = "X-Trace-Id",
                    required = false
            )
            String traceId
    ) {

        if (traceId == null) {
            traceId =
                    UUID.randomUUID()
                            .toString();
        }

        return eventService
                .createEvent(
                        request,
                        traceId
                );
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<EventResponse>
    getEventById(
            @PathVariable
            String eventId
    ) {

        return ResponseEntity.ok(
                eventService
                        .getEventById(
                                eventId
                        )
        );
    }

    @GetMapping
    public ResponseEntity<
            List<EventResponse>>
    getEventsByAccountId(

            @RequestParam
            String accountId
    ) {

        return ResponseEntity.ok(
                eventService
                        .getEventsByAccountId(
                                accountId
                        )
        );
    }
}