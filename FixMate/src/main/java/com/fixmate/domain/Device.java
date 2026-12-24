package com.fixmate.domain;

import java.util.Objects;

public class Device {

    private final Long id;
    private final String name;
    private final String category;
    private final String brand;
    private final String model;
    private final String manualText;

    public Device(Long id, String name, String category, String brand, String model, String manualText) {
        this.id = id;
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.brand = Objects.requireNonNull(brand, "brand must not be null");
        this.model = Objects.requireNonNull(model, "model must not be null");
        this.manualText = manualText;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getBrand() {
        return brand;
    }

    public String getModel() {
        return model;
    }

    public String getManualText() {
        return manualText;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Device that)) {
            return false;
        }
        return Objects.equals(id, that.id)
                && Objects.equals(name, that.name)
                && Objects.equals(category, that.category)
                && Objects.equals(brand, that.brand)
                && Objects.equals(model, that.model)
                && Objects.equals(manualText, that.manualText);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, category, brand, model, manualText);
    }

    @Override
    public String toString() {
        return "Device{id=" + id
                + ", name='" + name + '\''
                + ", category='" + category + '\''
                + ", brand='" + brand + '\''
                + ", model='" + model + '\'' + '}';
    }
}
