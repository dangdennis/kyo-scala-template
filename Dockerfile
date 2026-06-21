FROM eclipse-temurin:25-jdk-jammy AS build

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl ca-certificates \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

RUN curl -fsSL https://github.com/coursier/coursier/releases/latest/download/cs-x86_64-pc-linux.gz \
      -o /tmp/cs.gz \
    && gzip -d /tmp/cs.gz \
    && mv /tmp/cs /usr/local/bin/cs \
    && chmod +x /usr/local/bin/cs \
    && cs setup --yes

COPY . ./
RUN scala --power package . --assembly --main-class myapp.app.Main -o /app/app.jar

FROM eclipse-temurin:25-jre-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --from=build /app/app.jar /app/app.jar

EXPOSE 3000
CMD ["java", "-jar", "/app/app.jar"]
