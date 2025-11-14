package com.thales.genai.service;



import com.google.cloud.bigquery.*;
import com.thales.genai.dto.AccountInfo;

import org.springframework.stereotype.Service;

@Service
public class BigQueryService {

    // You must have GOOGLE_APPLICATION_CREDENTIALS set in your environment
    // or use explicit credentials via BigQueryOptions.newBuilder().setCredentials()

    public AccountInfo getAccountInfo(String accountId) {
        String query = String.format(
            "SELECT state, favorite_product FROM `your_project.your_dataset.account` WHERE accountid = '%s'",
            accountId
        );

        BigQuery bigquery = BigQueryOptions.getDefaultInstance().getService();
        QueryJobConfiguration queryConfig = QueryJobConfiguration.newBuilder(query).build();

        try {
            TableResult result = bigquery.query(queryConfig);

            for (FieldValueList row : result.iterateAll()) {
                String state = row.get("state").getStringValue();
                String favoriteProduct = row.get("favorite_product").getStringValue();
                return new AccountInfo(state, favoriteProduct,accountId);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Query was interrupted", e);
        }

        return null;
    }
}
