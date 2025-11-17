# ===== Build stage =====
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app

# 预热依赖
COPY pom.xml ./
COPY .mvn .mvn
COPY mvnw ./
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline

# 复制源码并打包
COPY src src
RUN ./mvnw -q -DskipTests package

# ===== Runtime stage =====
FROM eclipse-temurin:17-jre
WORKDIR /app

# 非 root 账户
RUN useradd -ms /bin/bash appuser
USER appuser

# 拷贝 fat jar
COPY --from=build /app/target/*.jar /app/app.jar

EXPOSE 8080
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75 -Dfile.encoding=UTF-8"
ENTRYPOINT ["sh","-c","java $JAVA_OPTS -jar /app/app.jar"]
