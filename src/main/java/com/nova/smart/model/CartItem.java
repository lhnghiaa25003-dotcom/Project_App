package com.nova.smart.model;

import java.math.BigDecimal;

/** Product and quantity requested for a sale. */
public record CartItem(long productId, BigDecimal quantity) {}
