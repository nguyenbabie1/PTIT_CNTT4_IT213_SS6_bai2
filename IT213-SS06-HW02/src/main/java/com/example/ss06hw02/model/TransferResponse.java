package com.example.ss06hw02.model;

import java.math.BigDecimal;

public record TransferResponse(
        String status,
        String transactionId,
        String message,
        BigDecimal remainingBalance) {
}
