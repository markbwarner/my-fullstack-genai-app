package com.thales.genai.db;

import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.BigQueryOptions;
import com.google.cloud.bigquery.QueryJobConfiguration;
import com.google.cloud.bigquery.TableResult;
import com.thales.genai.model.VectorResult;
import com.google.cloud.bigquery.FieldValueList;

import java.util.ArrayList;
import java.util.List;

public class VectorDbHelper {
	
    private static  String PROJECT_ID = "your_project";
    private static  String DATASET = "your_dataset";
    private static  String TABLE = "vector_table";
    private static  int K = 5; // top-k results
    
    public VectorDbHelper(String projectId,String dataset,String table) 
    {
    	this.DATASET = dataset;
    	this.PROJECT_ID = projectId;
    	this.TABLE = table;  	 	
    }

    private static BigQuery bigQueryClient = BigQueryOptions.getDefaultInstance().getService();

    /**
     * Performs a kNN search on BigQuery using the provided embedding vector.
     *
     * @param queryEmbedding The embedding vector to search for.
     * @return List of VectorResult objects with top-k similar items.
     * @throws Exception on query or parsing errors.
     */
    public static List<VectorResult> queryVectorDbBigQueryKNN(List<Float> queryEmbedding) throws Exception {
        if (queryEmbedding == null || queryEmbedding.isEmpty()) {
            return List.of();
        }

        // Convert List<Float> to BigQuery array string
        StringBuilder vectorLiteral = new StringBuilder("[");
        for (int i = 0; i < queryEmbedding.size(); i++) {
            vectorLiteral.append(queryEmbedding.get(i));
            if (i < queryEmbedding.size() - 1) {
                vectorLiteral.append(", ");
            }
        }
        vectorLiteral.append("]");

        // Build SQL kNN query
        String sql = String.format("""
                SELECT id, title, summary, source,
                       VECTOR_DISTANCE(embedding, %s, 'COSINE') AS similarity
                FROM `%s.%s.%s`
                ORDER BY similarity ASC
                LIMIT %d
                """, vectorLiteral, PROJECT_ID, DATASET, TABLE, K);

        QueryJobConfiguration queryConfig = QueryJobConfiguration.newBuilder(sql).build();

        TableResult result = bigQueryClient.query(queryConfig);

        List<VectorResult> vectorResults = new ArrayList<>();
        for (FieldValueList row : result.iterateAll()) {
            String title = row.get("title").isNull() ? "" : row.get("title").getStringValue();
            String summary = row.get("summary").isNull() ? "" : row.get("summary").getStringValue();
            String source = row.get("source").isNull() ? "" : row.get("source").getStringValue();
            float score = row.get("similarity").isNull() ? 0.0f : (float) row.get("similarity").getDoubleValue();

            vectorResults.add(new VectorResult(title, summary, source, score));
        }

        return vectorResults;
    } 

    public static List<VectorResult> queryVectorDbBigQuery(List<Float> embedding) throws Exception {
        BigQuery bigquery = BigQueryOptions.getDefaultInstance().getService();

        // Convert List<Float> embedding to BigQuery array format
        String embeddingArr = embedding.stream()
                .map(f -> f.toString())
                .reduce((a,b) -> a + ", " + b)
                .orElse("");

        String sql = String.format("""
            SELECT
                title,
                summary,
                source_url,
                distance
            FROM
                VECTOR_SEARCH(
                    TABLE `your_project.your_dataset.your_table`,
                    'embedding_column',
                    [%s],
                    TOP_K => 5,
                    DISTANCE_TYPE => 'COSINE'
                )
            ORDER BY distance
            LIMIT 5
            """, embeddingArr);

        QueryJobConfiguration queryConfig = QueryJobConfiguration.newBuilder(sql).build();

        TableResult result = bigquery.query(queryConfig);

        List<VectorResult> results = new ArrayList<>();
        for (FieldValueList row : result.iterateAll()) {
            String title = row.get("title").getStringValue();
            String summary = row.get("summary").getStringValue();
            String source = row.get("source_url").getStringValue();
            float score = (float) row.get("distance").getDoubleValue();

            results.add(new VectorResult(title, summary, source, score));
        }

        return results;
    }
}
