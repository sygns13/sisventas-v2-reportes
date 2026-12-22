# Spike descartable. Etapas: build (Maven), otra-base (Ubuntu, con DejaVu Sans Mono como única fuente del sistema) y final (distroless).
FROM maven:3.9-eclipse-temurin-21@sha256:99e61abcff91a9b1333463bd8451fb18495d6eba9250ac66a338b518f8278320 AS build
ARG PLANTILLAS=plantillas
WORKDIR /w
COPY pom.xml .
COPY src src
COPY humo humo
COPY plantillas plantillas
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp package -Dplantillas=/w/${PLANTILLAS} -DargLine=-Dplantillas=/w/${PLANTILLAS} 2>&1 | tee /w/build.log \
    && test -f target/spike.jar && jar tf target/spike.jar | grep -E '\.jasper$|jasperreports-|ecj|poi|zxing' | tee /w/contenido.txt

FROM eclipse-temurin:21-jre-noble@sha256:24993b031606539deb2743c4623a63285995177fcabbf8f99378a241dddab5f7 AS otra-base
# Sin ninguna fuente, AWT falla ("Fontconfig head is null") aunque Inter vaya en el JAR: hace falta al menos una.
RUN find /usr/share/fonts -name '*.ttf' ! -name DejaVuSansMono.ttf -delete && fc-cache -f && test "$(fc-list | wc -l)" = 1
ENV TZ=America/Lima
COPY --from=build /w/target/spike.jar /app.jar
USER 65532:65532
ENTRYPOINT ["java", "-jar", "/app.jar"]

FROM gcr.io/distroless/java21-debian13:nonroot@sha256:249e69f52732caa6fe4d316fbad209a624ca9652f9c3f61a0dfc91105bdee0e3 AS final
ENV TZ=America/Lima
COPY --from=build /w/target/spike.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
