package com.iews.backend.service;

import com.iews.backend.entity.BackupRecord;
import com.iews.backend.repository.BackupRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Backup service
 */
@Service
public class BackupService {

    @Autowired
    private BackupRecordRepository backupRecordRepository;

    @Value("${spring.datasource.url}")
    private String dbUrl;

    @Value("${spring.datasource.username}")
    private String dbUsername;

    @Value("${spring.datasource.password}")
    private String dbPassword;

    private static final String BACKUP_DIR = "backups";
    private static final int BACKUP_RETENTION_DAYS = 7;
    private static final org.slf4j.Logger logger = org.slf4j.LoggerFactory.getLogger(BackupService.class);

    /**
     * Manual backup
     */
    public BackupRecord manualBackup(Long adminId) {
        return performBackup("manual", adminId);
    }

    /**
     * Auto backup (runs at 02:00 daily)
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void autoBackup() {
        performBackup("auto", null);
    }

    /**
     * Perform backup
     */
    private BackupRecord performBackup(String backupType, Long createdBy) {
        try {
            // Create backup directory
            Path backupPath = Paths.get(BACKUP_DIR);
            if (!Files.exists(backupPath)) {
                Files.createDirectories(backupPath);
            }

            // Generate backup filename
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String backupFileName = "iews_backup_" + timestamp + ".sql";
            String backupFilePath = BACKUP_DIR + File.separator + backupFileName;

            // Extract DB name from JDBC URL
            DbTarget dbTarget = extractDbTarget(dbUrl);

            // Create record
            BackupRecord record = new BackupRecord();
            record.setBackupName(backupFileName);
            record.setFilePath(backupFilePath);
            record.setBackupType(backupType);
            record.setCreatedBy(createdBy);

            try {
                // Build mysqldump command
                String[] command = buildMysqldumpCommand(
                        dbUsername,
                        dbPassword,
                        dbTarget.host,
                        dbTarget.port,
                        dbTarget.dbName,
                        backupFilePath
                );

                // Run command
                ProcessBuilder processBuilder = new ProcessBuilder(command);
                processBuilder.redirectErrorStream(true);
                Process process = processBuilder.start();

                // Read output
                StringBuilder output = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line).append('\n');
                    }
                }

                int exitCode = process.waitFor();

                if (exitCode == 0) {
                    File file = new File(backupFilePath);
                    if (file.exists() && file.length() > 0) {
                        record.setFileSize(file.length());
                        record.setStatus("success");
                        logger.info("Backup success: {}, size: {} bytes", backupFileName, file.length());
                    } else {
                        record.setStatus("failed");
                        logger.error("Backup file is missing or empty: {}", backupFilePath);
                    }
                } else {
                    record.setStatus("failed");
                    logger.error("Backup command failed, exitCode: {}, output: {}", exitCode, output.toString());
                }
            } catch (Exception e) {
                record.setStatus("failed");
                logger.error("Backup execution error", e);
            }

            BackupRecord savedRecord = backupRecordRepository.save(record);
            cleanupExpiredBackups();
            return savedRecord;

        } catch (IOException e) {
            logger.error("Create backup directory failed", e);
            // Create failed record
            BackupRecord record = new BackupRecord();
            record.setBackupName("backup_failed_" + System.currentTimeMillis());
            record.setFilePath("");
            record.setBackupType(backupType);
            record.setCreatedBy(createdBy);
            record.setStatus("failed");
            record.setFileSize(0L);

            return backupRecordRepository.save(record);
        }
    }

    /**
     * 构造 mysqldump 命令（不依赖 shell 重定向，兼容 Windows / Linux）
     * 要求：运行环境已安装 mysqldump，并且在系统 PATH 中可直接调用。
     */
    private String[] buildMysqldumpCommand(
            String username,
            String password,
            String host,
            int port,
            String dbName,
            String outputFile
    ) {
        // 使用 --result-file 将导出结果直接写入指定文件，避免使用 ">" 重定向
        String resultFileArg = "--result-file=" + outputFile;
        return new String[]{
                "mysqldump",
                "--host=" + (host == null || host.isBlank() ? "localhost" : host),
                "--port=" + (port <= 0 ? 3306 : port),
                "-u" + username,
                "-p" + password,
                dbName,
                resultFileArg
        };
    }

    /**
     * Extract DB target (host/port/dbName) from JDBC url
     */
    private DbTarget extractDbTarget(String url) {
        // e.g. jdbc:mysql://mysql:3306/iews?useSSL=false&serverTimezone=Asia/Shanghai
        try {
            String noJdbcPrefix = url.startsWith("jdbc:") ? url.substring(5) : url;
            java.net.URI uri = java.net.URI.create(noJdbcPrefix);
            String path = uri.getPath(); // /iews

            if (path == null || path.isBlank() || "/".equals(path)) {
                throw new IllegalArgumentException("Cannot extract database name from url: " + url);
            }

            String dbName = path.startsWith("/") ? path.substring(1) : path;
            String host = uri.getHost(); // mysql / localhost
            int port = uri.getPort(); // 3306 or -1

            return new DbTarget(host, port, dbName);
        }catch (Exception e) {
            throw new IllegalArgumentException("Invalid datasource url: " + url, e);
        }
    }

    private static final class DbTarget {
        private final String host;
        private final int port;
        private final String dbName;

        private DbTarget(String host, int port, String dbName) {
            this.host = host;
            this.port = port;
            this.dbName = dbName;
        }
    }

    /**
     * 清理过期备份（仅保留最近 7 天）
     */
    private void cleanupExpiredBackups() {
        LocalDateTime cutoffTime = LocalDateTime.now().minusDays(BACKUP_RETENTION_DAYS);
        List<BackupRecord> expiredBackups = backupRecordRepository.findByCreatedAtBefore(cutoffTime);

        for (BackupRecord record : expiredBackups) {
            try {
                File file = new File(record.getFilePath());
                if (file.exists() && !file.delete()) {
                    logger.warn("Failed to delete expired backup file: {}", record.getFilePath());
                }
            } catch (Exception e) {
                logger.warn("Failed to delete expired backup file: {}", record.getFilePath(), e);
            }
        }

        if (!expiredBackups.isEmpty()) {
            backupRecordRepository.deleteAll(expiredBackups);
            logger.info("Cleaned {} expired backups older than {} days", expiredBackups.size(), BACKUP_RETENTION_DAYS);
        }
    }

    /**
     * Page query
     */
    public Page<BackupRecord> getAllBackups(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return backupRecordRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    /**
     * Delete backup
     */
    public void deleteBackup(Long id) {
        BackupRecord record = backupRecordRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Backup record not found"));

        // Delete file
        try {
            File file = new File(record.getFilePath());
            if (file.exists()) {
                // ignore result
                file.delete();
            }
        } catch (Exception ignored) {
        }

        // Delete db record
        backupRecordRepository.deleteById(id);
    }
}
