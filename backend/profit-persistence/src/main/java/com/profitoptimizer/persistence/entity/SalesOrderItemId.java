package com.profitoptimizer.persistence.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

public class SalesOrderItemId implements Serializable {
    private LocalDate orderDate;
    private Long id;

    public SalesOrderItemId() {}
    public SalesOrderItemId(LocalDate orderDate, Long id) { this.orderDate = orderDate; this.id = id; }

    public LocalDate getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDate orderDate) { this.orderDate = orderDate; }
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SalesOrderItemId that)) return false;
        return Objects.equals(orderDate, that.orderDate) && Objects.equals(id, that.id);
    }
    @Override
    public int hashCode() { return Objects.hash(orderDate, id); }
}
