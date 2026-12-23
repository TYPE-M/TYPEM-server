import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

/**
 * Claude Code의 작업이 끝날 때(Stop) 실행되는 훅.
 *
 * <p>src 아래에 커밋하지 않은 Java 변경이 있을 때만 spotlessApply를 돌린다. JDK만 있으면 Windows와 Mac에서 똑같이 동작하도록 Java로 만들었다.
 */
public class SpotlessOnStop {

    public static void main(String[] args) throws Exception {
        String input = new String(System.in.readAllBytes(), StandardCharsets.UTF_8);
        boolean alreadyRetried = input.matches("(?s).*\"stop_hook_active\"\\s*:\\s*true.*");

        Result changed =
                run("git", "status", "--porcelain", "--untracked-files=all", "--", "src/*.java");
        if (changed.exitCode() == 0 && changed.output().isBlank()) {
            return;
        }

        boolean windows = System.getProperty("os.name").toLowerCase().contains("win");
        Result spotless =
                windows
                        ? run("cmd", "/c", ".\\gradlew.bat", "spotlessApply", "-q")
                        : run("sh", "./gradlew", "spotlessApply", "-q");
        if (spotless.exitCode() == 0) {
            return;
        }

        System.err.println("spotlessApply가 실패했습니다.\n" + spotless.output());
        // 2로 끝나면 Claude가 오류를 보고 고친다. 이미 한 번 고친 뒤라면 반복하지 않도록 알리기만 한다.
        System.exit(alreadyRetried ? 1 : 2);
    }

    private static Result run(String... command) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder(List.of(command)).redirectErrorStream(true);
        String projectDir = System.getenv("CLAUDE_PROJECT_DIR");
        if (projectDir != null) {
            builder.directory(Path.of(projectDir).toFile());
        }
        builder.environment().put("JAVA_HOME", System.getProperty("java.home"));
        Process process = builder.start();
        process.getOutputStream().close();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return new Result(process.waitFor(), output);
    }

    private record Result(int exitCode, String output) {}
}
