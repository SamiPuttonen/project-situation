package com.situation.simulator.mobileunit.messaging;

public record PublishResult(
        String stream,
        long sequence,
        boolean duplicate) {
}