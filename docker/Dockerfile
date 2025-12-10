ARG env=dck

FROM eclipse-temurin:11.0.29_7-jre-ubi9-minimal AS base
RUN mkdir /opt/app
COPY target/scala-2.13/PublicEvents-assembly-0.0.1.jar /opt/app/lib/
COPY /conf/logback.xml /opt/app/conf/
COPY /docker/node.conf /opt/app/conf/
COPY /docker/node.sh /opt/app/
ARG PORT=8080
ENV PORT=${PORT}
WORKDIR /opt/app
EXPOSE ${PORT} 8558 25520

FROM base AS env-k8s
ENV CONFIG=""

FROM base AS env-dck
ENV CONFIG="-Dconfig.file=conf/node.conf"

FROM env-${env} AS final
ENTRYPOINT ["/opt/app/node.sh"]