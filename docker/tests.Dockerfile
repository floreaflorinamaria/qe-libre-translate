FROM eclipse-temurin:21-jdk

WORKDIR /tests

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q -o test-compile

ENTRYPOINT ["./mvnw", "-B", "-o", "test"]
CMD []
