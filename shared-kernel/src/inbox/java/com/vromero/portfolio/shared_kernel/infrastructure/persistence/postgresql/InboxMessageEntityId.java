package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import com.vromero.portfolio.shared_kernel.application.inbox.MessageType;

/**
 * Primary key of the {@code inbox_messages} table: the id of a message is unique only among those of its
 * type, so a message is identified by both.
 */
@Embeddable
record InboxMessageEntityId(@Column(name = "id") UUID messageId,
		@Enumerated(EnumType.STRING) @Column(name = "type", length = 100) MessageType type) {
}
