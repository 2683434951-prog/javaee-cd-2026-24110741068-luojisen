import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * 建库脚本执行器。
 * 本机 mysql 命令行客户端缺少 OpenSSL DLL 起不来，所以用 JDBC 执行 db 下的脚本。
 * 连接信息从 src/main/resources/db.properties 读取（该文件不进 Git）。
 *
 * 用法（在项目根目录执行）：
 *   java -cp <mysql-connector-j.jar> tools/InitDb.java
 * 不带参数时依次执行 db/01_schema.sql、db/02_data.sql；也可手动传入多个 sql 文件。
 */
public class InitDb {

    public static void main(String[] args) throws Exception {
        Path propsFile = Path.of("src/main/resources/db.properties");
        Properties props = new Properties();
        try (InputStreamReader reader = new InputStreamReader(
                Files.newInputStream(propsFile), StandardCharsets.UTF_8)) {
            props.load(reader);
        }

        // 连接时先不指定库，脚本里自己 CREATE DATABASE / USE
        String url = "jdbc:mysql://localhost:3306/"
                + "?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true";

        List<Path> files = new ArrayList<>();
        if (args.length > 0) {
            for (String a : args) {
                files.add(Path.of(a));
            }
        } else {
            files.add(Path.of("db/01_schema.sql"));
            files.add(Path.of("db/02_data.sql"));
        }

        try (Connection conn = DriverManager.getConnection(
                url, props.getProperty("db.username"), props.getProperty("db.password"))) {
            for (Path file : files) {
                String content = Files.readString(file, StandardCharsets.UTF_8);
                StringBuilder cleaned = new StringBuilder();
                for (String line : content.split("\n")) {
                    if (line.trim().startsWith("--")) {
                        continue;
                    }
                    cleaned.append(line).append('\n');
                }
                for (String raw : cleaned.toString().split(";")) {
                    String sql = raw.trim();
                    if (sql.isEmpty()) {
                        continue;
                    }
                    try (Statement st = conn.createStatement()) {
                        st.execute(sql);
                    }
                }
                System.out.println("executed " + file);
            }
            System.out.println("schema executed OK");

            try (Statement st = conn.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT (SELECT COUNT(*) FROM score_db.student),"
                                 + " (SELECT COUNT(*) FROM score_db.`user`),"
                                 + " (SELECT COUNT(*) FROM score_db.score),"
                                 + " (SELECT ROUND(AVG(score),2) FROM score_db.score WHERE course_name='Java程序设计')")) {
                if (rs.next()) {
                    System.out.println("students=" + rs.getInt(1)
                            + " users=" + rs.getInt(2)
                            + " scores=" + rs.getInt(3)
                            + " javaAvg=" + rs.getDouble(4));
                }
            }
        }
    }
}
