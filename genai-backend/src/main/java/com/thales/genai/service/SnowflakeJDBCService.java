package com.thales.genai.service;



import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.thales.genai.dto.AccountInfo;

public class SnowflakeJDBCService {

    private static final String SNOWFLAKE_URL = "jdbc:snowflake://<your_account>.snowflakecomputing.com";
    //When using snowflake the user/password would be coming from CipherTrust Secrets Manager as a dynamic secret. 
    private static final String USER = "<your_username>";
    private static final String PASSWORD = "<your_password>";
    private static final String WAREHOUSE = "<your_warehouse>";
    private static final String DATABASE = "<your_database>";
    private static final String SCHEMA = "<your_schema>";

    public AccountInfo getAccountInfo(String accountId) {
        String query = "SELECT state, favorite_product FROM account WHERE accountid = ?";
        AccountInfo accountInfo = null;

        try (Connection conn = DriverManager.getConnection(SNOWFLAKE_URL, USER, PASSWORD)) {

            // Configure session parameters
            conn.createStatement().execute("USE WAREHOUSE " + WAREHOUSE);
            conn.createStatement().execute("USE DATABASE " + DATABASE);
            conn.createStatement().execute("USE SCHEMA " + SCHEMA);

            try (PreparedStatement ps = conn.prepareStatement(query)) {
                ps.setString(1, accountId);

                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        String state = rs.getString("state");
                        String favoriteProduct = rs.getString("favorite_product");
                        accountInfo = new AccountInfo(state, favoriteProduct,accountId);
                    }
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return accountInfo;
    }
}
