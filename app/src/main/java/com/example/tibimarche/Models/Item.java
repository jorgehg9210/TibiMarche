package com.example.tibimarche.Models;

public class Item {

    private int id;
    private String name;
    private String img;
    private double price;
    private Server server;
    private String description;
    private int level;
    private int goldPaid;
    private String deliverTo = null;
    private Vocation vocation;
    private Status status;



    public Item(String name,
                String img,
                double price,
                Server server,
                String description,
                int level,
                int goldPaid,
                Vocation vocation,
                Status status) {
        this.name = name;
        this.img = img;
        this.price = price;
        this.server = server;
        this.description = description;
        this.level = level;
        this.goldPaid = goldPaid;
        this.deliverTo = null;       //no deliverTo on creation, unless you plan to add items that are already sold to use the app as a delivery reminder
        this.vocation = vocation;
        this.status = status;
    }

    //Constructor with API_Item (will this be used?)
    public Item (API_Item apiItem,
                 double price,
                 Server server,
                 int level,
                 int goldPaid,
                 Vocation vocation,
                 Status status
                 ) {
        this.name = apiItem.getName();
        this.img = apiItem.getImg();
        this.price = price;
        this.server = server;
        this.description = apiItem.getDescription();
        this.level = level;
        this.goldPaid = goldPaid;
        this.deliverTo = null;       //no deliverTo on creation
        this.vocation = vocation;
        this.status = status;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getImg() {
        return img;
    }

    public void setImg(String img) {
        this.img = img;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public Server getServer() {
        return server;
    }

    public void setServer(Server server) {
        this.server = server;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getGoldPaid() {
        return goldPaid;
    }

    public void setGoldPaid(int goldPaid) {
        this.goldPaid = goldPaid;
    }

    public String getDeliverTo() {
        return deliverTo;
    }

    public void setDeliverTo(String deliverTo) {
        this.deliverTo = deliverTo;
    }

    public Vocation getVocation() {
        return vocation;
    }

    public boolean canBeUsedBy(Vocation vocation) {

        if (this.vocation == Vocation.ANY) {return true;}
        else
        {
            return (this.vocation == Vocation.ANY || this.vocation == vocation) ? true : false;
        }
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public boolean isAvailable() {
        return (this.status.isAvailable() ? true : false);
    }


    //Methods that do actions to a FN

    private void requiredStatus(Status expected, String action) {
        if (status != expected) {
            throw new IllegalStateException("Cannot " + action + ": item is " + status
                    + " but must be " + expected);
        }
    }

    public void addToCart() {
        requiredStatus(Status.Available, "add to cart");
        status = Status.In_Cart;
    }

    public void removeFromCart() {
        requiredStatus(Status.In_Cart, "remove from cart");
        status = Status.Available;
        deliverTo = null;
    }

    public void markSold() {
        requiredStatus(Status.In_Cart, "mark sold");
        if (deliverTo == null || deliverTo.trim().isEmpty()) {
            throw new IllegalStateException("Cannot mark sold: deliverTo is required.");
        }
        status = Status.Sold;
    }

    public void markDelivered() {
        requiredStatus(Status.Sold, "mark delivered");
        status = Status.Delivered;
    }


    public boolean isDelivered() {

        return (status == Status.Delivered) ? true : false;
    }
}
