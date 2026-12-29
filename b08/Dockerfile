# MiniStock - dùng chung cho stock-service và gateway (khác nhau ở lệnh chạy)
# Giai đoạn 1: biên dịch
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY src ./src
COPY lib ./lib
RUN mkdir -p out && javac --release 17 -encoding UTF-8 -cp "lib/*" -d out $(find src -name '*.java')

# Giai đoạn 2: chạy (chỉ cần JRE, nhỏ hơn)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/out ./out
COPY lib ./lib
# Trình điều khiển PostgreSQL (nếu chưa có trong lib/ thì tải khi build)
ADD https://repo1.maven.org/maven2/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar /app/lib/postgresql-42.7.4.jar
CMD ["java", "-cp", "out:lib/*", "ministock.app.Gateway"]
