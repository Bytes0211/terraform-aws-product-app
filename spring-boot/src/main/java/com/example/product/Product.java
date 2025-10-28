package com.example.product;

public class Product {
    private String productName;
    private String productId;
    private Double salesPrice;
    private String date;
    private String salesperson;

    public Product() {
    }

    public Product(String productName, String productId, Double salesPrice, String date, String salesperson) {
        this.productName = productName;
        this.productId = productId;
        this.salesPrice = salesPrice;
        this.date = date;
        this.salesperson = salesperson;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public Double getSalesPrice() {
        return salesPrice;
    }

    public void setSalesPrice(Double salesPrice) {
        this.salesPrice = salesPrice;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getSalesperson() {
        return salesperson;
    }

    public void setSalesperson(String salesperson) {
        this.salesperson = salesperson;
    }
}
