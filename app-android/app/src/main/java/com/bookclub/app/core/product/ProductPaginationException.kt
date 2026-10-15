package com.bookclub.app.core.product

/** A malformed or runaway page chain is a visible load failure, never a partial success. */
class ProductPaginationException(message: String) : IllegalStateException(message)
