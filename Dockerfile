FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY backend/src src
COPY public/ /app/public/
COPY deploy/PrepareDownloads.java /app/PrepareDownloads.java
RUN java /app/PrepareDownloads.java /app/public/downloads
RUN mkdir classes && javac --release 17 -encoding UTF-8 -d classes src/*.java

FROM eclipse-temurin:21-jre
LABEL org.opencontainers.image.version="7.9.23"
WORKDIR /app
RUN useradd --system --uid 10001 gunny && mkdir -p /app/data && chown gunny /app/data
VOLUME ["/app/data"]
ENV GUNNY_BALANCE_FILE=/app/data/balance.properties
COPY --from=build /app/classes /app/classes
COPY backend/assets/ /app/assets1/
COPY backend/tribal.properties /app/tribal.properties
COPY --from=build /app/public/ /app/public/
# Never publish an old/missing Java ME build under a new backend version.
RUN cd /app/public/downloads \
 && test -s Gunny-E72-2009-Online-7923.jar \
 && test -s Gunny-E6-Online-7923.jar \
 && test -s Gunny-E72-2009-Online-7923.jad \
 && test -s Gunny-E6-Online-7923.jad \
 && test -s Gunny-640x360-Online-7923.jar \
 && test -s Gunny-640x360-Online-7923.jad \
 && test "$(wc -l < Gunny-7923-SHA256.txt)" -eq 6 \
 && grep -q '  Gunny-E72-2009-Online-7923.jar$' Gunny-7923-SHA256.txt \
 && grep -q '  Gunny-E72-2009-Online-7923.jad$' Gunny-7923-SHA256.txt \
 && grep -q '  Gunny-E6-Online-7923.jar$' Gunny-7923-SHA256.txt \
 && grep -q '  Gunny-E6-Online-7923.jad$' Gunny-7923-SHA256.txt \
 && grep -q '  Gunny-640x360-Online-7923.jar$' Gunny-7923-SHA256.txt \
 && grep -q '  Gunny-640x360-Online-7923.jad$' Gunny-7923-SHA256.txt \
 && grep '\.jar$' Gunny-7923-SHA256.txt | sha256sum -c - \
 && grep -q '^MIDlet-Version: 7\.9\.23' Gunny-E72-2009-Online-7923.jad \
 && grep -q '^MIDlet-Version: 7\.9\.23' Gunny-E6-Online-7923.jad \
 && grep -q '^MIDlet-Version: 7\.9\.23' Gunny-640x360-Online-7923.jad
USER gunny
ENV PORT=8080
ENV TCP_PORT=22122
EXPOSE 8080 22122
CMD ["java","-Xms32m","-Xmx256m","-Djava.awt.headless=true","-cp","classes","GunnyServer"]
