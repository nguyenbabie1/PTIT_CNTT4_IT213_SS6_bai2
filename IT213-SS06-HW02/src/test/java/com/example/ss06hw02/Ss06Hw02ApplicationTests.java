package com.example.ss06hw02;

import java.math.BigDecimal;
import java.util.function.Function;

import com.example.ss06hw02.config.BankTransferToolConfiguration;
import com.example.ss06hw02.model.TransferRequest;
import com.example.ss06hw02.model.TransferResponse;
import org.junit.jupiter.api.Test;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class Ss06Hw02ApplicationTests {

    @Autowired
    @Qualifier("bankTransferTool")
    private Function<TransferRequest, TransferResponse> bankTransferTool;

    @Autowired
    private ToolCallbackResolver toolCallbackResolver;

    @Test
    void bankTransferFunctionReturnsSuccessAndFailedResponses() {
        TransferResponse success = bankTransferTool.apply(new TransferRequest(
                "0123456789", "0987654321", new BigDecimal("2500000")));

        assertThat(success.status()).isEqualTo("SUCCESS");
        assertThat(success.transactionId()).startsWith("TXN-");
        assertThat(success.remainingBalance()).isEqualByComparingTo("7500000");

        TransferResponse failed = bankTransferTool.apply(new TransferRequest(
                "0123456789", "0987654321", new BigDecimal("8000000")));

        assertThat(failed.status()).isEqualTo("FAILED");
        assertThat(failed.transactionId()).isNull();
        assertThat(failed.message()).contains("Insufficient balance");
        assertThat(failed.remainingBalance()).isEqualByComparingTo("7500000");
    }

    @Test
    void bankTransferToolIsResolvableWithDetailedMetadata() {
        ToolCallback tool = toolCallbackResolver.resolve("bankTransferTool");

        assertThat(tool).isNotNull();
        assertThat(tool.getToolDefinition().name()).isEqualTo("bankTransferTool");
        assertThat(tool.getToolDefinition().description())
                .isEqualTo(BankTransferToolConfiguration.TOOL_DESCRIPTION);
        assertThat(tool.getToolDefinition().inputSchema())
                .contains("sourceAccount", "destinationAccount", "amount")
                .contains("Source bank account number", "Destination bank account number")
                .contains("Positive transfer amount in VND");

        String toolResult = tool.call("""
                {
                  "sourceAccount": "0123456789",
                  "destinationAccount": "0987654321",
                  "amount": 10000001
                }
                """);
        assertThat(toolResult)
                .contains("\"status\":\"FAILED\"")
                .contains("Insufficient balance");
    }

}
