package kr.co.tororang.support;

import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * 테스트 DB: JVM 하나에 Testcontainers PostgreSQL 하나(결정 20261218-auth-db).
 * 스키마는 project-docs/db 의 DDL 파일을 그대로 쓴다(앱이 스키마를 만들지 않는다).
 * 테스트 데이터는 테스트마다 고정된 공급자 사용자 ID 로 넣고 다른 데이터를 지우지 않는다.
 */
public final class PostgresTestDatabase {

    /** backend 폴더(Gradle 테스트 작업 폴더) 기준 DDL 경로 */
    private static final Path DDL = Path.of("..", "project-docs", "db", "20261218-01-ddl-auth-member.sql");

    private static PostgreSQLContainer container;

    private PostgresTestDatabase() {
    }

    public static synchronized PostgreSQLContainer container() {
        if (container == null) {
            if (!Files.isRegularFile(DDL)) {
                throw new IllegalStateException("DDL 파일이 없다: " + DDL.toAbsolutePath());
            }
            PostgreSQLContainer c = new PostgreSQLContainer("postgres:17-alpine")
                    .withCopyFileToContainer(MountableFile.forHostPath(DDL),
                            "/docker-entrypoint-initdb.d/01-ddl-auth-member.sql");
            c.start();
            container = c;
        }
        return container;
    }

    public static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> container().getJdbcUrl());
        registry.add("spring.datasource.username", () -> container().getUsername());
        registry.add("spring.datasource.password", () -> container().getPassword());
        registry.add("spring.datasource.hikari.maximum-pool-size", () -> "3");
    }
}
