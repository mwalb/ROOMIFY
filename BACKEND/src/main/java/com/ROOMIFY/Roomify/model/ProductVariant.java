package com.ROOMIFY.Roomify.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProductVariant {
    private String id = "";
    private String name = "";
    private int packSize = 1;
    private String unit = "pcs";
    private double price = 0.0;
    private int stockQuantity = 1;

    public ProductVariant() {}
}
