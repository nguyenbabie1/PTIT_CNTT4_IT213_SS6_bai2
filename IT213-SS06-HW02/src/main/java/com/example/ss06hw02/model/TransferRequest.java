package com.example.ss06hw02.model;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record TransferRequest(
        @JsonPropertyDescription("Source bank account number from which money will be debited, for example 0123456789.")
        String sourceAccount,

        @JsonPropertyDescription("Destination bank account number that will receive the money, for example 0987654321.")
        String destinationAccount,

        @JsonPropertyDescription("Positive transfer amount in VND. The simulated source-account balance is 10,000,000 VND.")
        BigDecimal amount) {
}
