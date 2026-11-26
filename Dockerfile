FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src src
RUN mvn -B -ntp -DskipTests package \
    && mvn -B -ntp org.apache.maven.plugins:maven-dependency-plugin:3.9.0:copy \
        -Dartifact=org.postgresql:postgresql:42.7.14 \
        -DoutputDirectory=/build/driver -Dmdep.stripVersion=true

FROM quay.io/wildfly/wildfly:42.0.0.Final-jdk21
ENV JDK_JAVA_OPTIONS="-XX:-UseBASE64Intrinsics"
COPY --from=build --chown=jboss:root /build/driver/postgresql.jar /tmp/postgresql.jar
COPY --chown=jboss:root configure-wildfly.cli /tmp/configure-wildfly.cli
RUN "$JBOSS_HOME/bin/jboss-cli.sh" --file=/tmp/configure-wildfly.cli \
    && rm /tmp/postgresql.jar /tmp/configure-wildfly.cli
COPY --from=build --chown=jboss:root /build/target/ROOT.war /opt/jboss/wildfly/standalone/deployments/ROOT.war
CMD ["/bin/sh", "-c", "exec \"$JBOSS_HOME/bin/standalone.sh\" -c standalone-full.xml -b 0.0.0.0 -Djboss.http.port=${PORT:-8080}"]
