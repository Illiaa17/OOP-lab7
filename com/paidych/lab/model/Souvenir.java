package com.paidych.lab.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;


public record Souvenir(
    long id,
    String name,
    BigDecimal price,
    int quantity,
    LocalDate addedOn,
    long categoryId) {

  public static final long NEW_ID = 0;

  public Souvenir {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Souvenir name must not be blank");
    }
    if (price == null || price.signum() < 0) {
      throw new IllegalArgumentException("Souvenir price must not be negative");
    }
    if (quantity < 0) {
      throw new IllegalArgumentException("Souvenir quantity must not be negative");
    }
    if (addedOn == null) {
      throw new IllegalArgumentException("Souvenir addedOn must not be null");
    }
    if (categoryId <= 0) {
      throw new IllegalArgumentException("Souvenir must belong to a category");
    }
    price = price.setScale(2, RoundingMode.HALF_UP);
  }

  public static Souvenir create(
      String name, BigDecimal price, int quantity, LocalDate addedOn, long categoryId) {
    return new Souvenir(NEW_ID, name, price, quantity, addedOn, categoryId);
  }

  public Souvenir withId(long newId) {
    return new Souvenir(newId, name, price, quantity, addedOn, categoryId);
  }
}
