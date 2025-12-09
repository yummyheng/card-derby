package com.example.card.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

@Component
@Slf4j
public class DatabaseInitializer implements CommandLineRunner {

    @Autowired
    private DataSource dataSource;

    /**
     * 检查数据库表是否存在，如果不存在则执行初始化脚本
     */
    public void initializeDatabase() {
        try (Connection connection = dataSource.getConnection()) {
            if (!tableExists(connection, "card_trade_history")) {
                log.info("card_trade_history表不存在，开始初始化数据库...");
                executeInitScript();
                log.info("数据库初始化完成");
            } else {
                log.info("card_trade_history表已存在，跳过数据库初始化");
            }
        } catch (Exception e) {
            log.error("数据库初始化失败", e);
            throw new RuntimeException("数据库初始化失败", e);
        }
    }

    /**
     * 检查指定表是否存在
     */
    private boolean tableExists(Connection connection, String tableName) throws Exception {
        try (Statement statement = connection.createStatement()) {
            String sql = "SELECT COUNT(*) FROM SYS.SYSTABLES WHERE TABLENAME = ?";
            try (java.sql.PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, tableName.toUpperCase()); // Derby将表名存储为大写
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1) > 0;
                    }
                }
            }
            return false;
        }
    }

    /**
     * 执行数据库初始化脚本
     */
    private void executeInitScript() {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource("derby_init.sql"));
        populator.setContinueOnError(false);
        populator.setSeparator(";");
        DatabasePopulatorUtils.execute(populator, dataSource);
    }
    
    @Override
    public void run(String... args) throws Exception {
        initializeDatabase();
    }

    /**
     * 主方法，用于直接执行数据库初始化
     */
    public static void main(String[] args) {
        log.info("=== 开始执行数据库初始化 ===");
        
        // 创建Spring应用上下文
        ApplicationContext context = SpringApplication.run(DatabaseInitializer.class, args);
        
        // 获取DatabaseInitializer实例
        DatabaseInitializer initializer = context.getBean(DatabaseInitializer.class);
        
        // 执行数据库初始化
        initializer.initializeDatabase();
        
        // 输出表结构信息
        try (Connection connection = initializer.dataSource.getConnection()) {
            log.info("\n=== 数据库表结构信息 ===");
            printTableStructure(connection, "CARD_TRADE_HISTORY");
            
            // 执行简单的查询，确认数据存在
            try (Statement stmt = connection.createStatement()) {
                ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM card_trade_history");
                if (rs.next()) {
                    log.info("\n=== 数据记录统计 ===");
                    log.info("card_trade_history表中共有 {} 条记录", rs.getInt(1));
                    
                    // 显示前几条记录
                    rs = stmt.executeQuery("SELECT id, trade_date, trade_amount FROM card_trade_history ORDER BY trade_date DESC LIMIT 5");
                    logger.info("\n=== 最近5条交易记录 ===");
                    logger.info("ID\t\t交易日期\t\t交易金额");
                    logger.info("-------------------------------------------");
                    while (rs.next()) {
                        logger.info("{}		{}		{}", 
                                  rs.getString("id"),
                                  rs.getString("trade_date"),
                                  rs.getDouble("trade_amount"));
                    }
                }
            }
            
        } catch (Exception e) {
            logger.error("获取表结构信息失败", e);
        }
        
        logger.info("\n=== 数据库初始化完成 ===");
        
        // 关闭应用上下文
        SpringApplication.exit(context);
    }
    
    /**
     * 打印表结构信息
     */
    private static void printTableStructure(Connection connection, String tableName) throws Exception {
        try (Statement statement = connection.createStatement()) {
            // 查询表结构
            String sql = "SELECT * FROM SYS.SYSTABLES t JOIN SYS.SYSCOLUMNS c ON t.TABLEID = c.REFERENCEID " +
                         "WHERE t.TABLENAME = ? ORDER BY c.COLUMNNAME";
            try (java.sql.PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setString(1, tableName);
                try (ResultSet rs = ps.executeQuery()) {
                    logger.info("表名: {}", tableName);
                    logger.info("列名\t\t数据类型\t\t长度\t可空");
                    logger.info("-------------------------------------------");
                    while (rs.next()) {
                        String columnName = rs.getString("COLUMNNAME");
                        String columnType = rs.getString("COLUMNTYPE");
                        int columnSize = rs.getInt("COLUMNSIZE");
                        boolean isNullable = rs.getBoolean("NULLABLE");
                        
                        logger.info("{}\t\t{}\t\t{}\t{}", 
                                  columnName,
                                  columnType,
                                  columnSize,
                                  isNullable ? "是" : "否");
                    }
                }
            }
        }
    }
}