FROM eclipse-temurin:17-jre-jammy

WORKDIR /app

COPY genai-backend-service-0.0.1-SNAPSHOT.jar app.jar
COPY gemalto-salesengineer-yourservice.json gemalto-salesengineer-yourservice.json

EXPOSE 8085

ENV GOOGLE_APPLICATION_CREDENTIALS=/app/gemalto-salesengineer-yourservice.json
ENV CRDPIP=yourcrdpserver
ENV CSM_ACCESSID=yourcsmaccessid
ENV CSM_ACCESSKEY=yourcsmaccesskey
ENV CSM_SECRET=/folder/yourcsmsecret
ENV CSM_URL=https://yourcsm_url
ENV PROJECTID=/folder/projectid
ENV VERTEXAI_LOCATION=/folder/location
ENV VERTEXAI_MODEL_NAME=/folder/model_name
ENV BATCHSIZE=1000
ENV DEFAULTMETADATA=1001000
ENV DEFAULTMODE=internal
ENV DEFAULTCHARPOLICY=char-internal
ENV DEFAULTNBRCHARPOLICY=nbr-char-internal
ENV DEFAULTNBRNBRPOLICY=nbr-nbr-internal
ENV DEFAULTINTERNALCHARPOLICY=char-internal
ENV DEFAULTINTERNALNBRCHARPOLICY=nbr-char-internal
ENV DEFAULTINTERNALNBRNBRPOLICY=nbr-nbr-internal
ENV DEFAULTEXTERNALCHARPOLICY=char-external
ENV DEFAULTEXTERNALNBRCHARPOLICY=nbr-char-external
ENV DEFAULTEXTERNALNBRNBRPOLICY=nbr-nbr-external
ENV DEFAULTREVEALUSER=admin
ENV MYDEBUG=false


ENTRYPOINT ["java", "-jar", "app.jar"]
