package com.eventledger.gateway.dto;

import com.eventledger.gateway.entity.EventType;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountTransactionRequest {

    private String eventId;

    private EventType type;

    private BigDecimal amount;

    private Instant eventTimestamp;
}