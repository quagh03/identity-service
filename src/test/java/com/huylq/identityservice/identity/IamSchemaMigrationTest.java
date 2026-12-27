package com.huylq.identityservice.identity;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.huylq.identityservice.TestcontainersConfiguration;
import com.huylq.identityservice.identity.domain.AccountStatus;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class IamSchemaMigrationTest {

  private static final UUID ALICE_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
  private static final UUID ADMIN_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");
  private static final UUID LOCKED_ID = UUID.fromString("33333333-3333-4333-8333-333333333333");
  private static final UUID DISABLED_ID = UUID.fromString("44444444-4444-4444-8444-444444444444");
  private static final UUID USER_ROLE_ID = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
  private static final UUID ADMIN_ROLE_ID = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");
  private static final UUID ORDERS_READ_ID = UUID.fromString("cccccccc-cccc-4ccc-8ccc-cccccccccccc");
  private static final UUID ORDERS_WRITE_ID = UUID.fromString("dddddddd-dddd-4ddd-8ddd-dddddddddddd");

  @Autowired
  private JdbcTemplate jdbcTemplate;

  @Autowired
  private Flyway flyway;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Test
  void flywayCreatesIamTablesAndIndexes() {
    assertThat(tableExists("users")).isTrue();
    assertThat(tableExists("roles")).isTrue();
    assertThat(tableExists("permissions")).isTrue();
    assertThat(tableExists("user_roles")).isTrue();
    assertThat(tableExists("role_permissions")).isTrue();
    assertThat(indexExists("idx_users_email")).isTrue();
    assertThat(indexExists("idx_users_status")).isTrue();
    assertThat(constraintExists("users_status_check")).isTrue();
  }

  @Test
  void seedMigrationInsertsTheFourSpikeAccounts() {
    List<Map<String, Object>> users = jdbcTemplate.queryForList(
        """
        SELECT id, username, email, status, password_hash
        FROM users
        ORDER BY username
        """);

    assertThat(users).hasSize(4);
    assertSeedUser(users, "admin", ADMIN_ID, "admin@example.test", AccountStatus.ACTIVE);
    assertSeedUser(users, "alice", ALICE_ID, "alice@example.test", AccountStatus.ACTIVE);
    assertSeedUser(users, "disabled", DISABLED_ID, "disabled@example.test", AccountStatus.DISABLED);
    assertSeedUser(users, "locked", LOCKED_ID, "locked@example.test", AccountStatus.LOCKED);
  }

  @Test
  void seedMigrationAssignsRolesAndPermissions() {
    assertThat(roleName(ALICE_ID)).isEqualTo("USER");
    assertThat(roleName(ADMIN_ID)).isEqualTo("ADMIN");
    assertThat(roleName(LOCKED_ID)).isEqualTo("USER");
    assertThat(roleName(DISABLED_ID)).isEqualTo("USER");

    assertThat(permissionCodes(USER_ROLE_ID)).containsExactly("orders.read");
    assertThat(permissionCodes(ADMIN_ROLE_ID)).containsExactly("orders.read", "orders.write");
    assertThat(permissionId("orders.read")).isEqualTo(ORDERS_READ_ID);
    assertThat(permissionId("orders.write")).isEqualTo(ORDERS_WRITE_ID);
  }

  @Test
  void secondFlywayRunDoesNotReapplyMigrations() {
    int appliedBefore = flyway.info().applied().length;

    var result = flyway.migrate();

    assertThat(result.migrationsExecuted).isZero();
    assertThat(flyway.info().applied()).hasSize(appliedBefore);
    assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users", Integer.class)).isEqualTo(4);
  }

  private void assertSeedUser(
      List<Map<String, Object>> users,
      String username,
      UUID id,
      String email,
      AccountStatus status) {
    Map<String, Object> user = users.stream()
        .filter(row -> username.equals(row.get("username")))
        .findFirst()
        .orElseThrow();

    assertThat(user.get("id")).isEqualTo(id);
    assertThat(user.get("email")).isEqualTo(email);
    assertThat(user.get("status")).isEqualTo(status.name());

    String passwordHash = (String) user.get("password_hash");
    assertThat(passwordHash).startsWith("{argon2}$argon2id$");
    assertThat(passwordHash).contains("m=19456,t=2,p=1");
    assertThat(passwordEncoder.matches(localPassphrase(username), passwordHash)).isTrue();
  }

  private static String localPassphrase(String username) {
    return username + " local passphrase";
  }

  private boolean tableExists(String tableName) {
    Integer count = jdbcTemplate.queryForObject(
        """
        SELECT COUNT(*)
        FROM information_schema.tables
        WHERE table_schema = 'public' AND table_name = ?
        """,
        Integer.class,
        tableName);
    return count != null && count == 1;
  }

  private boolean indexExists(String indexName) {
    Integer count = jdbcTemplate.queryForObject(
        """
        SELECT COUNT(*)
        FROM pg_indexes
        WHERE schemaname = 'public' AND indexname = ?
        """,
        Integer.class,
        indexName);
    return count != null && count == 1;
  }

  private boolean constraintExists(String constraintName) {
    Integer count = jdbcTemplate.queryForObject(
        """
        SELECT COUNT(*)
        FROM information_schema.table_constraints
        WHERE table_schema = 'public' AND constraint_name = ?
        """,
        Integer.class,
        constraintName);
    return count != null && count == 1;
  }

  private String roleName(UUID userId) {
    return jdbcTemplate.queryForObject(
        """
        SELECT r.name
        FROM user_roles ur
        JOIN roles r ON r.id = ur.role_id
        WHERE ur.user_id = ?
        """,
        String.class,
        userId);
  }

  private List<String> permissionCodes(UUID roleId) {
    return jdbcTemplate.queryForList(
        """
        SELECT p.code
        FROM role_permissions rp
        JOIN permissions p ON p.id = rp.permission_id
        WHERE rp.role_id = ?
        ORDER BY p.code
        """,
        String.class,
        roleId);
  }

  private UUID permissionId(String code) {
    return jdbcTemplate.queryForObject(
        "SELECT id FROM permissions WHERE code = ?",
        UUID.class,
        code);
  }
}
