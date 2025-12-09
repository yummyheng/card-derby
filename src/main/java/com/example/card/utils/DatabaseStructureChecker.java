package com.example.card.utils;

import lombok.extern.slf4j.Slf4j;

import java.sql.*;

/**
 * 数据库结构检查工具类
 */
@Slf4j
public class DatabaseStructureChecker {
    
    // 数据库连接信息
    private static final String URL = "jdbc:derby:/Users/hengzai/javaAIProject/debugProject/card-derby/carddb";
    private static final String USERNAME = "app";
    private static final String PASSWORD = "";
    
    public static void main(String[] args) {
        logger.info("=== 数据库结构检查工具 ===");
        
        try (Connection connection = DriverManager.getConnection(URL, USERNAME, PASSWORD)) {
            logger.info("成功连接到数据库: {}", URL);
            
            // 检查并显示表结构
            logger.info("\n=== 表结构信息 ===");
            checkTableStructure(connection, "card_trade_history");
            
            // 检查数据
            logger.info("\n=== 数据信息 ===");
            checkData(connection);
            
        } catch (SQLException e) {
            logger.error("数据库操作失败: {}", e.getMessage());
            e.printStackTrace();
        }
        
        logger.info("\n=== 检查完成 ===");
    }
    
    /**
     * 检查表结构
     */
    private static void checkTableStructure(Connection connection, String tableName) throws SQLException {
        DatabaseMetaData metaData = connection.getMetaData();
        
        // 获取表列信息
        try (ResultSet columns = metaData.getColumns(null, "APP", tableName.toUpperCase(), "%")) {
            logger.info("表名: {}", tableName);
            logger.info("列名\t\t数据类型\t\t长度\t可空\t主键");
            logger.info("-------------------------------------------");
            
            while (columns.next()) {
                String columnName = columns.getString("COLUMN_NAME");
                String dataType = columns.getString("TYPE_NAME");
                int columnSize = columns.getInt("COLUMN_SIZE");
                boolean nullable = columns.getInt("NULLABLE") == ResultSetMetaData.columnNullable;
                
                // 检查是否为主键
                boolean isPrimaryKey = false;
                try (ResultSet primaryKeys = metaData.getPrimaryKeys(null, "APP", tableName.toUpperCase())) {
                    while (primaryKeys.next()) {
                        if (primaryKeys.getString("COLUMN_NAME").equals(columnName)) {
                            isPrimaryKey = true;
                            break;
                        }
                    }
                }
                
                logger.info("{}\t\t{}\t\t{}\t{}\t{}", 
                          columnName,
                          dataType,
                          columnSize,
                          nullable ? "是" : "否",
                          isPrimaryKey ? "是" : "否");
            }
        }
    }
    
    /**
     * 检查数据
     */
    private static void checkData(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            // 查询记录数
            try (ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM card_trade_history")) {
                if (rs.next()) {
                    int count = rs.getInt(1);
                    logger.info("card_trade_history表中共有 {} 条记录", count);
                }
            }
            
            // 查询前5条记录
            try (ResultSet rs = statement.executeQuery(
                    "SELECT id, trade_date, trade_amount FROM card_trade_history ORDER BY trade_date DESC LIMIT 5")) {
                logger.info("\n最近5条交易记录:");
                logger.info("ID\t\t交易日期\t\t交易金额");
                logger.info("-------------------------------------------");
                
                while (rs.next()) {
                    String id = rs.getString("id");
                    String tradeDate = rs.getString("trade_date");
                    double tradeAmount = rs.getDouble("trade_amount");
                    
                    logger.info("{}\t\t{}\t\t{}", id, tradeDate, tradeAmount);
                    logger.info("ID类型: {}", id.getClass().getName());
                }
            }
        }
    }
}