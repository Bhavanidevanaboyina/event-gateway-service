package com.eventledger.gateway.client;

import com.eventledger.gateway.dto.AccountTransactionRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(
        name = "account-service",
        url = "${account-service.url}"
)
public interface AccountServiceClient {

    @PostMapping(
            "/accounts/{accountId}/transactions"
    )
    void applyTransaction(
            @PathVariable String accountId,

            @RequestBody
            AccountTransactionRequest request,

            @RequestHeader("X-Trace-Id")
            String traceId
    );
}