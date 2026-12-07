/**
 * Framework-free description of a search (ADR-0039): filters, sort, page and size, and the page of
 * results it returns. It describes what is searched, not how: each adapter translates it into a
 * query through the white list of its aggregate.
 */
package com.vromero.portfolio.shared_kernel.domain.criteria;
