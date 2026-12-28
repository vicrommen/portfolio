package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data access to {@link InboxMessageEntity}. A detail of the PostgreSQL inbox.
 */
interface InboxMessageJpaRepository extends JpaRepository<InboxMessageEntity, InboxMessageEntityId> {

	/**
	 * Inserts the message unless it is already stored. If another transaction has inserted it and has not
	 * ended yet, waits for it.
	 *
	 * @return the number of rows inserted: 1, or 0 if it was already stored
	 */
	// Native: ON CONFLICT tells a repeated message from any other error of the database, without one.
	// The parameter is named with @Param: the shared kernel is not compiled with -parameters.
	@Modifying
	@Query(value = """
			insert into inbox_messages (id, type, processed_at)
			values (:#{#message.id.messageId()}, :#{#message.id.type().name()}, :#{#message.processedAt})
			on conflict (id, type) do nothing
			""", nativeQuery = true)
	int insertIfAbsent(@Param("message") InboxMessageEntity message);

}
