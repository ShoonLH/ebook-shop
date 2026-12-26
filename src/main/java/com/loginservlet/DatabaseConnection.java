package com.loginservlet;
import java.sql.*;
final class DatabaseConnection {
    static Connection open() throws SQLException {
        String url=System.getenv("EBOOK_DB_URL"), user=System.getenv("EBOOK_DB_USER"), password=System.getenv("EBOOK_DB_PASSWORD");
        if(url==null||user==null||password==null) throw new SQLException("Configure the local database first.");
        try { Class.forName("com.mysql.cj.jdbc.Driver"); } catch(ClassNotFoundException e) { throw new SQLException("MySQL driver unavailable",e); }
        return DriverManager.getConnection(url,user,password);
    }
}
