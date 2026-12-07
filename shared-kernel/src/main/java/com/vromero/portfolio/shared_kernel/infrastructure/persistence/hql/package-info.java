/**
 * HQL translation of searches (ADR-0039, ADR-0038): the white list of the searchable fields of an
 * aggregate and the translator that turns a criteria into a query with bound parameters. It only
 * produces text and parameters, so it adds no third-party dependency (ADR-0017).
 */
package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;
