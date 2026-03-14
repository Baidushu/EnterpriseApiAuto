package com.tech.pojo;

public class Order {
    // 这里的字段要和数据库以及 API 返回的字段一一对应
    private long id;
    private int petId;
    private int quantity;
    private String status;
    private boolean complete;

    // --- 构造方法 1：为了兼容之前的 testCreateOrder (2个参数) ---
    public Order(int petId, int quantity) {
        this.petId = petId;
        this.quantity = quantity;
    }

    // --- 构造方法 2：为了支持现在的数据库校验用例 (5个参数) ---
    public Order(long id, int petId, int quantity, String status, boolean complete) {
        this.id = id;
        this.petId = petId;
        this.quantity = quantity;
        this.status = status;
        this.complete = complete;
    }

    // 默认构造方法 (Jackson 反序列化必须)
    public Order() {}

    // --- Getter 和 Setter (或者直接用 Lombok 的 @Data) ---
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public int getPetId() { return petId; }
    public void setPetId(int petId) { this.petId = petId; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isComplete() { return complete; }
    public void setComplete(boolean complete) { this.complete = complete; }
}