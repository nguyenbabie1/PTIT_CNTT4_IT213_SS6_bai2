package com.example.ss06hw02.config;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import com.example.ss06hw02.model.TransferRequest;
import com.example.ss06hw02.model.TransferResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;

@Configuration(proxyBeanMethods = false)
public class BankTransferToolConfiguration {

    public static final BigDecimal INITIAL_BALANCE = new BigDecimal("10000000");

    public static final String TOOL_DESCRIPTION = """
            Transfer money between two bank accounts through a simulated Core Banking system.
            Use this tool only when the user explicitly wants to make a bank transfer and has
            provided the source account, destination account, and a positive amount in VND.
            The tool checks the simulated source-account balance (initially 10,000,000 VND),
            debits the amount when sufficient, and returns SUCCESS with a unique transactionId.
            If the balance is insufficient or the input is invalid, it returns FAILED and a
            human-readable explanation; it never debits money on a failed request.
            """;

    private static final Logger log = LoggerFactory.getLogger(BankTransferToolConfiguration.class);

    @Bean("bankTransferTool")
    @Description(TOOL_DESCRIPTION)
    Function<TransferRequest, TransferResponse> bankTransferTool() {
        AtomicReference<BigDecimal> sourceBalance = new AtomicReference<>(INITIAL_BALANCE);

        return request -> {
            if (request == null) {
                return failed("Transfer request must not be null.", sourceBalance.get());
            }
            if (request.sourceAccount() == null || request.sourceAccount().isBlank()) {
                return failed("Source account must not be blank.", sourceBalance.get());
            }
            if (request.destinationAccount() == null || request.destinationAccount().isBlank()) {
                return failed("Destination account must not be blank.", sourceBalance.get());
            }
            if (request.sourceAccount().equals(request.destinationAccount())) {
                return failed("Source and destination accounts must be different.", sourceBalance.get());
            }
            if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
                return failed("Transfer amount must be greater than zero.", sourceBalance.get());
            }

            while (true) {
                BigDecimal currentBalance = sourceBalance.get();
                if (currentBalance.compareTo(request.amount()) < 0) {
                    return failed("Insufficient balance. Available balance is "
                            + currentBalance.toPlainString() + " VND.", currentBalance);
                }

                BigDecimal remainingBalance = currentBalance.subtract(request.amount());
                if (sourceBalance.compareAndSet(currentBalance, remainingBalance)) {
                    return new TransferResponse(
                            "SUCCESS",
                            "TXN-" + UUID.randomUUID().toString().replace("-", ""),
                            "Transfer completed successfully.",
                            remainingBalance);
                }
            }
        };
    }

    @Bean
    ToolCallback bankTransferToolCallback(
            @Qualifier("bankTransferTool") Function<TransferRequest, TransferResponse> transferFunction) {
        return FunctionToolCallback.builder("bankTransferTool", transferFunction)
                .description(TOOL_DESCRIPTION)
                .inputType(TransferRequest.class)
                .build();
    }

    @Bean
    ApplicationRunner bankTransferToolRegistrationLogger(ToolCallbackResolver resolver) {
        return args -> {
            ToolCallback registeredTool = resolver.resolve("bankTransferTool");
            if (registeredTool == null) {
                throw new IllegalStateException("AI Tool 'bankTransferTool' was not registered");
            }
            log.info("AI Tool registered successfully: name={}, callbackType={}, description={}",
                    registeredTool.getToolDefinition().name(),
                    registeredTool.getClass().getSimpleName(),
                    registeredTool.getToolDefinition().description().replaceAll("\\s+", " ").trim());
            log.info("AI Tool input schema: {}",
                    registeredTool.getToolDefinition().inputSchema().replaceAll("\\s+", " ").trim());
        };
    }

    private static TransferResponse failed(String message, BigDecimal remainingBalance) {
        return new TransferResponse("FAILED", null, message, remainingBalance);
    }
}
