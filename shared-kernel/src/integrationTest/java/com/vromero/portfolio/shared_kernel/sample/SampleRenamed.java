package com.vromero.portfolio.shared_kernel.sample;

import java.time.Instant;
import java.util.UUID;

import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;

/** Event of the sample use case. */
public record SampleRenamed(UUID sampleId, Instant occurredAt) implements DomainEvent {
}
