package com.gazeus.clippercreator.media;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Component
public class ProcessRunner {

    private static final Logger log = LoggerFactory.getLogger(ProcessRunner.class);

    public void run(List<String> command, Path logFile) {
        run(command, logFile, command.getFirst());
    }

    public void run(List<String> command, Path logFile, String logPrefix) {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true);
        try {
            Files.createDirectories(logFile.getParent());
            log.info("[{}] starting: {}", logPrefix, String.join(" ", command));
            Process process = builder.start();
            streamProcessOutput(process, logFile, logPrefix);
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                log.error("[{}] failed with exit code {}. See {}", logPrefix, exitCode, logFile.toAbsolutePath());
                throw new MediaProcessingException("Command failed with exit code " + exitCode + ": " + String.join(" ", command));
            }
            log.info("[{}] finished successfully. Log file: {}", logPrefix, logFile.toAbsolutePath());
        } catch (IOException e) {
            log.error("[{}] could not run command. See {}", logPrefix, logFile.toAbsolutePath(), e);
            throw new MediaProcessingException("Could not run command: " + String.join(" ", command), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("[{}] command interrupted. See {}", logPrefix, logFile.toAbsolutePath());
            throw new MediaProcessingException("Command interrupted: " + String.join(" ", command), e);
        }
    }

    private void streamProcessOutput(Process process, Path logFile, String logPrefix) throws IOException {
        StringBuilder line = new StringBuilder();
        byte[] buffer = new byte[1024];
        try (OutputStream fileOutput = Files.newOutputStream(logFile)) {
            int read;
            while ((read = process.getInputStream().read(buffer)) != -1) {
                fileOutput.write(buffer, 0, read);
                fileOutput.flush();
                appendAndLogLines(new String(buffer, 0, read, StandardCharsets.UTF_8), line, logPrefix);
            }
        }
        logRemainingLine(line, logPrefix);
    }

    private void appendAndLogLines(String chunk, StringBuilder line, String logPrefix) {
        for (int i = 0; i < chunk.length(); i++) {
            char value = chunk.charAt(i);
            if (value == '\n' || value == '\r') {
                logRemainingLine(line, logPrefix);
            } else {
                line.append(value);
            }
        }
    }

    private void logRemainingLine(StringBuilder line, String logPrefix) {
        if (line.isEmpty()) {
            return;
        }
        log.info("[{}] {}", logPrefix, line);
        line.setLength(0);
    }
}
