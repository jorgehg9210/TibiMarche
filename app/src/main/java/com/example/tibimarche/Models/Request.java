package com.example.tibimarche.Models;

import java.util.Date;

public class Request {



    private String id;
    private String itemName;
    private Server server;
    private String buyerId;
    private Date createdAt;
    private RequestStatus status = RequestStatus.OPEN;


    public Request() {
    }

    public enum RequestStatus { OPEN, CLOSED, FULFILLED }

    public Request(String itemName, Server server, String buyerId) {
        if (itemName == null || itemName.trim().isEmpty()) {
            throw new IllegalArgumentException("Item name is required.");
        }
        if (server == null) {
            throw new IllegalArgumentException("Server is required.");
        }
        this.itemName = itemName.trim();
        this.server = server;
        this.buyerId = buyerId;
        this.createdAt = new Date();
    }



    public void markFulfilled() {
        status = RequestStatus.FULFILLED;
    }

    public void markClosed() {
        status = RequestStatus.CLOSED;
    }

    public void markOpen() {
        status = RequestStatus.OPEN;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public Server getServer() {
        return server;
    }

    public void setServer(Server server) {
        this.server = server;
    }

    public String getBuyerId() {
        return buyerId;
    }

    public void setBuyerId(String buyerId) {
        this.buyerId = buyerId;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void setStatus(RequestStatus status) {
        this.status = status;
    }

}
