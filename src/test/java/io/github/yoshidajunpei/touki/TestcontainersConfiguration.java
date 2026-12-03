package io.github.yoshidajunpei.touki;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * テスト用に本番と同じバージョンの PostgreSQL をコンテナで起動し、接続情報を自動設定する。
 * ローカル環境（compose.yaml）と同じく、docs/db の DDL → DML で初期化する。
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final String INIT_DIR = "/docker-entrypoint-initdb.d/";

    @Bean
    @ServiceConnection
    PostgreSQLContainer<?> postgresContainer() {
        return new PostgreSQLContainer<>(DockerImageName.parse("postgres:17"))
                .withEnv("TZ", "Asia/Tokyo")
                .withEnv("PGTZ", "Asia/Tokyo")
                .withCopyFileToContainer(MountableFile.forHostPath("docs/db/ddl/touki-ddl.sql"),
                        INIT_DIR + "01_touki-ddl.sql")
                .withCopyFileToContainer(MountableFile.forHostPath("docs/db/dml/touki-dml.sql"),
                        INIT_DIR + "02_touki-dml.sql");
    }
}
