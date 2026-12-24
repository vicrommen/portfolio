package com.vromero.portfolio.shared_kernel.sample;

import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

/** Mapper of the event of the sample use case. */
public class SampleRenamedMapper implements OutboxEventMapper<SampleRenamed> {

	@Override
	public Class<SampleRenamed> eventType() {
		return SampleRenamed.class;
	}

	@Override
	public OutboxEventEntity toOutboxEvent(SampleRenamed event) {
		return new OutboxEventEntity("sample", event.sampleId(), "sample.renamed.v1",
				"{\"sampleId\": \"" + event.sampleId() + "\"}", event.occurredAt());
	}

}
