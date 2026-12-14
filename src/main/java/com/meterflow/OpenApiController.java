package com.meterflow;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class OpenApiController {

    @GetMapping(value = "/v3/api-docs", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> openApiSpec() {
        return Map.of(
            "openapi", "3.0.3",
            "info", Map.of(
                "title", "MeterFlow Usage-Based Billing API",
                "version", "2.0.0",
                "description", "CSE 444 Usage-Based Billing Engine for SaaS and API Products"
            ),
            "paths", Map.of(
                "/api/plans", Map.of("get", Map.of("summary", "List plans"), "post", Map.of("summary", "Create versioned plan")),
                "/api/plans/{id}/simulate", Map.of("get", Map.of("summary", "Simulate usage bill")),
                "/api/subscriptions", Map.of("get", Map.of("summary", "List subscriptions"), "post", Map.of("summary", "Create subscription")),
                "/api/subscriptions/{id}/change-plan", Map.of("post", Map.of("summary", "Mid-cycle plan change with proration")),
                "/api/usage", Map.of("post", Map.of("summary", "Ingest single idempotent usage event")),
                "/api/usage/batch", Map.of("post", Map.of("summary", "Batch ingest up to 1,000 events with 72h late tracking")),
                "/api/usage/subscription/{id}/live-spend", Map.of("get", Map.of("summary", "Cached live spend & budget alerts (50/80/100%)")),
                "/api/invoices/billing-run", Map.of("post", Map.of("summary", "Execute idempotent billing run with VAT & credits")),
                "/api/payments/{id}/retry", Map.of("post", Map.of("summary", "Execute dunning retry (Day 1, 3, 7)")),
                "/api/notifications/{id}/replay", Map.of("post", Map.of("summary", "Replay HMAC-SHA256 signed webhook"))
            )
        );
    }

    @GetMapping(value = "/swagger-ui.html", produces = MediaType.TEXT_HTML_VALUE)
    public String swaggerUi() {
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <title>MeterFlow OpenAPI Docs</title>
              <link rel="stylesheet" href="https://unpkg.com/swagger-ui-dist@5/swagger-ui.css" />
            </head>
            <body>
              <div id="swagger-ui"></div>
              <script src="https://unpkg.com/swagger-ui-dist@5/swagger-ui-bundle.js"></script>
              <script>
                SwaggerUIBundle({ url: '/v3/api-docs', dom_id: '#swagger-ui' });
              </script>
            </body>
            </html>
            """;
    }
}