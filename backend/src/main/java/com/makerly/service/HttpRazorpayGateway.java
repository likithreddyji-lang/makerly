package com.makerly.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.makerly.config.AppProperties;
import com.makerly.exception.BadRequestException;
import com.makerly.exception.ConfigurationException;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

/**
 * Calls Razorpay Orders API in test/live mode using server-side credentials.
 */
@Service
public class HttpRazorpayGateway implements RazorpayGateway {

    private final AppProperties properties;
    private final RestTemplate restTemplate = new RestTemplate();

    public HttpRazorpayGateway(AppProperties properties) {
        this.properties = properties;
    }

    @Override
    public String createOrder(long amountPaise, String receipt, String currency) {
        AppProperties.Razorpay cfg = properties.razorpay();
        if (cfg == null || isBlank(cfg.keyId()) || isBlank(cfg.keySecret())) {
            throw new ConfigurationException(
                    "Razorpay configuration is missing. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
        }

        String auth = Base64.getEncoder().encodeToString(
                (cfg.keyId() + ":" + cfg.keySecret()).getBytes(StandardCharsets.UTF_8));
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(HttpHeaders.AUTHORIZATION, "Basic " + auth);

        Map<String, Object> body = Map.of(
                "amount", amountPaise,
                "currency", currency,
                "receipt", receipt
        );

        try {
            ResponseEntity<JsonNode> resp = restTemplate.postForEntity(
                    "https://api.razorpay.com/v1/orders",
                    new HttpEntity<>(body, headers),
                    JsonNode.class);
            if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null || !resp.getBody().has("id")) {
                throw new BadRequestException("Failed to create Razorpay payment order.");
            }
            return resp.getBody().get("id").asText();
        } catch (RestClientException e) {
            throw new BadRequestException("Unable to reach Razorpay Orders API.");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
