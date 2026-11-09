package com.example.keycloak.auth.registration;

import java.util.Arrays;
import java.util.List;

public enum BusinessType {
    Pharmacy,
    Agriculture,
    Grocery,
    TechnologyStore,
    Electronics,
    Clothing,
    Restaurant,
    FoodAndBeverage,
    Healthcare,
    Education,
    Construction,
    Automotive,
    BeautyAndPersonalCare,
    HomeAndFurniture,
    Wholesale,
    Retail,
    Other;

    public static List<String> names() {
        return Arrays.stream(values()).map(Enum::name).toList();
    }

    /**
     * Case-sensitive on purpose.
     */
    public static boolean isValid(String value) {
        return value != null && names().contains(value);
    }
}
