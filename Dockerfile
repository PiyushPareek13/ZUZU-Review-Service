services:
  db:
    image: postgres:16
    environment:
      POSTGRES_USER: reviews
      POSTGRES_PASSWORD: reviews
      POSTGRES_DB: reviews
    ports: ["5432:5432"]
  app:
    build: .
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/reviews
      SPRING_DATASOURCE_USERNAME: reviews
      SPRING_DATASOURCE_PASSWORD: reviews
      APP_S3_BUCKET: your-bucket
    depends_on: [db]