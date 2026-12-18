/**
 * HQL translation of searches (ADR-0039, ADR-0038): the translator that turns a criteria accepted by
 * a white list into a query with bound parameters, and the optional mappings of the fields whose
 * names differ from the attributes of the entity. It only produces text and parameters, so it adds
 * no third-party dependency (ADR-0017).
 */
package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;
