package com.fixtrack.util;

import com.fixtrack.entity.Product;
import com.fixtrack.entity.Repair;
import java.math.BigDecimal;
import java.util.Comparator;

/**
 * Named Comparator implementations for sorting Product entities in different ways.
 */
public final class ProductComparators {

    private ProductComparators() {}

    public static final Comparator<Product> BY_PURCHASE_DATE_DESC =
            Comparator.comparing(Product::getPurchaseDate, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(Product::getId, Comparator.nullsLast(Comparator.reverseOrder()));

    public static final Comparator<Product> BY_PRICE_DESC =
            Comparator.comparing(Product::getPurchasePrice, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(Product::getName, String.CASE_INSENSITIVE_ORDER);

    public static final Comparator<Product> BY_REPAIR_COST_DESC =
            Comparator.comparing((Product p) -> p.getRepairs().stream()
                    .map(Repair::getCost)
                    .reduce(BigDecimal.ZERO, BigDecimal::add))
                    .reversed()
                    .thenComparing(Product::getName, String.CASE_INSENSITIVE_ORDER);
}
