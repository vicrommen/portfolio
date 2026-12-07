package com.vromero.portfolio.shared_kernel.domain.criteria;

/**
 * Rules of the page number and page size, shared by {@link Criteria} and {@link Page}: pages start
 * at 0, and a page has between {@link #MIN} and {@link #MAX} items, so a single search cannot
 * return a whole table.
 */
final class PageSize {

	static final int MIN = 1;
	static final int MAX = 100;

	private PageSize() {
	}

	static int requirePage(String name, int page) {
		if (page < 0) {
			throw new NegativePageException(name, page);
		}
		return page;
	}

	static int requireSize(String name, int size) {
		if (size < MIN || size > MAX) {
			throw new PageSizeOutOfRangeException(name, size);
		}
		return size;
	}

}
