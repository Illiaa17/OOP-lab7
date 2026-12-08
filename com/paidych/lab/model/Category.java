package com.paidych.lab.model;

public record Category(long id, String name, String description) {

  public static final long NEW_ID = 0;

  public Category {
    if (name == null || name.isBlank()) {
      throw new IllegalArgumentException("Category name must not be blank");
    }
    if (description == null) {
      description = "";
    }
  }

  public static Category create(String name, String description) {
    return new Category(NEW_ID, name, description);
  }
  public Category withId(long newId) {
    return new Category(newId, name, description);
  }
}
