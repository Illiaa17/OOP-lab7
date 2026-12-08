package com.paidych.lab.test;

import com.paidych.lab.dao.CategoryDao;
import com.paidych.lab.dao.JdbcCategoryDao;
import com.paidych.lab.dao.JdbcSouvenirDao;
import com.paidych.lab.dao.SouvenirDao;
import com.paidych.lab.db.ConnectionProvider;
import com.paidych.lab.db.H2ConnectionProvider;
import com.paidych.lab.db.SchemaInitializer;
import com.paidych.lab.exception.DataAccessException;
import com.paidych.lab.model.Category;
import com.paidych.lab.model.Souvenir;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;


public final class PersistenceLayerTest {

  private static final LocalDate TEST_DATE = LocalDate.of(2026, 12, 8);

  private PersistenceLayerTest() {}

  public static void main(String[] args) throws SQLException {
    System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));

    ConnectionProvider connectionProvider = new H2ConnectionProvider();
    checkConnection(connectionProvider);

    SchemaInitializer schema = new SchemaInitializer(connectionProvider);
    schema.dropTables();
    schema.createTables();
    System.out.println("Таблиці categories і souvenirs створено.");

    CategoryDao categoryDao = new JdbcCategoryDao(connectionProvider);
    SouvenirDao souvenirDao = new JdbcSouvenirDao(connectionProvider);

    testCategoryCrud(categoryDao);
    testSouvenirCrud(categoryDao, souvenirDao);
    testConstraints(categoryDao, souvenirDao);

    System.out.println();
    System.out.println("=== Усі перевірки пройдено успішно ===");
  }

  private static void checkConnection(ConnectionProvider connectionProvider) throws SQLException {
    try (Connection connection = connectionProvider.getConnection()) {
      check(connection.isValid(2), "Базу даних підключено");
    }
  }

  private static void testCategoryCrud(CategoryDao categoryDao) {
    printTitle("CRUD для категорій");

    Category magnets = categoryDao.insert(Category.create("Магніти", "Магніти на холодильник"));
    categoryDao.insert(Category.create("Кружки", "Керамічні кружки з символікою"));
    categoryDao.insert(Category.create("Футболки", "Футболки з принтами міст"));
    Category postcards = categoryDao.insert(Category.create("Листівки", "Паперові листівки"));
    check(magnets.id() > 0, "INSERT: база призначила id=" + magnets.id());

    List<Category> all = categoryDao.findAll();
    printAll(all);
    check(all.size() == 4, "SELECT (всі): знайдено 4 категорії");

    check(categoryDao.findById(magnets.id()).orElseThrow().equals(magnets),
        "SELECT (за id): отримано ту саму категорію");
    check(categoryDao.findByName("Листівки").isPresent(), "SELECT (за назвою): знайдено");
    check(categoryDao.findById(9999).isEmpty(), "SELECT (за id): неіснуючий id не знайдено");

    Category renamed = new Category(magnets.id(), "Магніти", "Магніти з видами Ужгорода");
    check(categoryDao.update(renamed), "UPDATE: запис знайдено й оновлено");
    check(categoryDao.findById(magnets.id()).orElseThrow().description().equals(
            "Магніти з видами Ужгорода"),
        "UPDATE: зміни збережено в базі");

    check(categoryDao.delete(postcards.id()), "DELETE: категорію видалено");
    check(categoryDao.findById(postcards.id()).isEmpty(), "DELETE: запис більше не існує");
    check(!categoryDao.delete(postcards.id()), "DELETE: повторне видалення повертає false");
  }

  private static void testSouvenirCrud(CategoryDao categoryDao, SouvenirDao souvenirDao) {
    printTitle("CRUD для сувенірів");

    long magnetsId = categoryDao.findByName("Магніти").orElseThrow().id();
    long mugsId = categoryDao.findByName("Кружки").orElseThrow().id();
    long shirtsId = categoryDao.findByName("Футболки").orElseThrow().id();

    Souvenir castle = souvenirDao.insert(
        Souvenir.create("Магніт «Ужгородський замок»", new BigDecimal("85"), 40, TEST_DATE,
            magnetsId));
    souvenirDao.insert(
        Souvenir.create("Магніт «Дерев'яна церква»", new BigDecimal("90.50"), 25, TEST_DATE,
            magnetsId));
    souvenirDao.insert(
        Souvenir.create("Кружка «Закарпаття»", new BigDecimal("220"), 15, TEST_DATE, mugsId));
    Souvenir sakura = souvenirDao.insert(
        Souvenir.create("Кружка «Сакура»", new BigDecimal("240"), 10, TEST_DATE, mugsId));
    souvenirDao.insert(
        Souvenir.create("Футболка «Ужгород»", new BigDecimal("450"), 12, TEST_DATE, shirtsId));
    check(castle.id() > 0, "INSERT: база призначила id=" + castle.id());

    List<Souvenir> all = souvenirDao.findAll();
    printAll(all);
    check(all.size() == 5, "SELECT (всі): знайдено 5 сувенірів");
    check(souvenirDao.findById(castle.id()).orElseThrow().equals(castle),
        "SELECT (за id): отримано той самий сувенір");

    check(souvenirDao.findByCategoryId(mugsId).size() == 2,
        "SELECT (зв'язок 1:N): у категорії «Кружки» 2 сувеніри");
    check(souvenirDao.findByCategoryName("Магніти").size() == 2,
        "SELECT (JOIN): у категорії «Магніти» 2 сувеніри");

    Souvenir cheaper = new Souvenir(sakura.id(), sakura.name(), new BigDecimal("199.99"), 8,
        sakura.addedOn(), sakura.categoryId());
    check(souvenirDao.update(cheaper), "UPDATE: запис знайдено й оновлено");
    Souvenir reloaded = souvenirDao.findById(sakura.id()).orElseThrow();
    check(reloaded.price().compareTo(new BigDecimal("199.99")) == 0 && reloaded.quantity() == 8,
        "UPDATE: нова ціна та кількість збережені");

    check(souvenirDao.delete(castle.id()), "DELETE: сувенір видалено");
    check(souvenirDao.findById(castle.id()).isEmpty(), "DELETE: запис більше не існує");
    check(souvenirDao.findAll().size() == 4, "DELETE: у таблиці залишилось 4 сувеніри");
  }

  private static void testConstraints(CategoryDao categoryDao, SouvenirDao souvenirDao) {
    printTitle("Обмеження зв'язку «один до багатьох»");

    expectFailure(
        () -> souvenirDao.insert(
            Souvenir.create("Сувенір без категорії", new BigDecimal("10"), 1, TEST_DATE, 9999)),
        "Сувенір із неіснуючою категорією відхилено (FOREIGN KEY)");

    expectFailure(
        () -> categoryDao.insert(Category.create("Магніти", "Дубль назви")),
        "Категорію з повторною назвою відхилено (UNIQUE)");

    Category mugs = categoryDao.findByName("Кружки").orElseThrow();
    expectFailure(
        () -> categoryDao.delete(mugs.id()),
        "Категорію, у якій є сувеніри, видалити не можна (FOREIGN KEY)");

    for (Souvenir souvenir : souvenirDao.findByCategoryId(mugs.id())) {
      souvenirDao.delete(souvenir.id());
    }
    check(categoryDao.delete(mugs.id()), "Після видалення сувенірів категорію видалено");
  }

  private static void expectFailure(Runnable action, String message) {
    try {
      action.run();
    } catch (DataAccessException e) {
      check(true, message);
      return;
    }
    throw new AssertionError("Очікувалась DataAccessException: " + message);
  }

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError("ПРОВАЛЕНО: " + message);
    }
    System.out.println("  [OK] " + message);
  }

  private static void printTitle(String title) {
    System.out.println();
    System.out.println("--- " + title + " ---");
  }

  private static void printAll(List<?> items) {
    for (Object item : items) {
      System.out.println("  " + item);
    }
  }
}
