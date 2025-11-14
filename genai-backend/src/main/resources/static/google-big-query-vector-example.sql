CREATE TABLE `your_project.your_dataset.vector_table` (
  id STRING NOT NULL,
  title STRING,
  summary STRING,
  source STRING,
  embedding ARRAY<FLOAT64>,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);


INSERT INTO `your_project.your_dataset.vector_table` (id, title, summary, source, embedding)
VALUES 
  ('vec1', 'Camping Tent', 'Lightweight 2-person tent', 'store_catalog', [0.01, 0.12, 0.33, 0.44]),
  ('vec2', 'Sleeping Bag', 'Down sleeping bag for cold weather', 'store_catalog', [0.05, 0.23, 0.31, 0.41]),
  ('vec3', 'Backpack', 'Durable hiking backpack', 'store_catalog', [0.07, 0.11, 0.29, 0.39]);

  
  CREATE INDEX vector_index
ON `your_project.your_dataset.vector_table`(embedding)
OPTIONS (
  storage_type = 'VECTOR',
  distance_measure = 'COSINE'  -- or 'EUCLIDEAN'
);


DECLARE query_vector ARRAY<FLOAT64>;
SET query_vector = [0.02, 0.15, 0.30, 0.40];

SELECT id, title, summary, source,
       VECTOR_DISTANCE(embedding, query_vector, 'COSINE') AS similarity
FROM `your_project.your_dataset.vector_table`
ORDER BY similarity ASC
LIMIT 5;


