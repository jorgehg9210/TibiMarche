package com.example.tibimarche.models;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The one item model of the app.
 *
 * An Item can be made in two ways:
 *  1. From the item catalog (assets/items.json, read by ItemCatalog): only name, description, img,
 *     level and vocations are known. The store fields (id, price, server, goldPaid, status, deliverTo)
 *     stay empty until the admin fills them in when saving the item for sale.
 *  2. With every field at once (first constructor below).
 *
 * Vocations are kept in two fields, the same way Firebase stores them (items/{id}):
 *  - vocations: the full list, e.g. [DRUID, SORCERER]. [ANY] means every vocation.
 *  - vocation:  the old single value: the vocation when there is exactly one, otherwise ANY.
 *               Kept so older code (and the website) that only knows one vocation keeps working.
 */
public class Item {

    private int id;
    private String name;
    private String img;              // "items/xxx.gif" (picture in the app's assets) or an http(s) link
    private double price;
    private Server server;
    private String description;
    private int level;
    private int goldPaid;
    private String deliverTo = null;
    private Vocation vocation;       // single value (see the class comment)
    private List<Vocation> vocations = new ArrayList<>();   // full list (see the class comment)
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
        this.vocations.add(vocation);   // keep the list in step with the single value
        this.status = status;
    }

    /**
     * Item made from a catalog entry (assets/items.json).
     * The store fields stay empty: id 0, price 0, server null, goldPaid 0, status null, deliverTo null.
     * Fill them in with the setters when the admin saves the item.
     *
     * @param vocations who can use it, e.g. [KNIGHT] or [ANY] for every vocation
     */
    public Item(String name,
                String description,
                String img,
                int level,
                List<Vocation> vocations) {
        this.name = name;
        this.description = description;
        this.img = img;
        this.level = level;
        setVocations(vocations);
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

    /** The full vocation list, e.g. [DRUID, SORCERER]. [ANY] means every vocation. Read-only. */
    public List<Vocation> getVocations() {
        return Collections.unmodifiableList(vocations);
    }

    /**
     * Sets the vocation list and the single value together, with the same rule ItemRepository uses
     * when it writes to Firebase: exactly one vocation -> that one, otherwise ANY.
     */
    public void setVocations(List<Vocation> vocations) {
        this.vocations = new ArrayList<>(vocations);
        this.vocation = (vocations.size() == 1) ? vocations.get(0) : Vocation.ANY;
    }

    /** True if a character of this vocation can use the item. */
    public boolean canBeUsedBy(Vocation vocation) {
        // No list (should not happen): fall back to the single value, as before.
        if (vocations.isEmpty()) {
            return this.vocation == Vocation.ANY || this.vocation == vocation;
        }
        // Otherwise use the list, so an item for [DRUID, SORCERER] is not shown to a knight.
        return vocations.contains(Vocation.ANY) || vocations.contains(vocation);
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
